package com.pulsewatch.auth.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class RsaKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(RsaKeyConfig.class);

    @Bean
    RSAKey rsaKey(JwtProperties props) throws GeneralSecurityException {
        boolean hasPrivate = props.privateKeyPem() != null && !props.privateKeyPem().isBlank();
        boolean hasPublic = props.publicKeyPem() != null && !props.publicKeyPem().isBlank();

        RSAPublicKey publicKey;
        RSAPrivateKey privateKey;

        if (hasPrivate && hasPublic) {
            privateKey = parsePrivateKey(props.privateKeyPem());
            publicKey = parsePublicKey(props.publicKeyPem());
            log.info("Loaded configured RSA key pair for JWT signing (kid={})", props.keyId());
        } else if (hasPrivate || hasPublic) {
            throw new IllegalStateException(
                    "Both pulsewatch.jwt.private-key-pem and pulsewatch.jwt.public-key-pem must be set together");
        } else {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            publicKey = (RSAPublicKey) pair.getPublic();
            privateKey = (RSAPrivateKey) pair.getPrivate();
            log.info("No RSA key pair configured; generated ephemeral 2048-bit RSA key for JWT signing (kid={}). "
                    + "Configure JWT_PRIVATE_KEY_PEM and JWT_PUBLIC_KEY_PEM in production.", props.keyId());
        }

        return new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(props.keyId())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .build();
    }

    @Bean
    JWKSet publicJwkSet(RSAKey rsaKey) {
        // Expose ONLY the public key in the JWKS endpoint.
        return new JWKSet(rsaKey.toPublicJWK());
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey rsaKey) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey rsaKey) throws JOSEException {
        return NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static RSAPrivateKey parsePrivateKey(String raw) throws GeneralSecurityException {
        byte[] der = decodePemOrBase64Pem(raw, "PRIVATE KEY");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return (RSAPrivateKey) kf.generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    private static RSAPublicKey parsePublicKey(String raw) throws GeneralSecurityException {
        byte[] der = decodePemOrBase64Pem(raw, "PUBLIC KEY");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return (RSAPublicKey) kf.generatePublic(new X509EncodedKeySpec(der));
    }

    private static byte[] decodePemOrBase64Pem(String raw, String expectedLabel) {
        String trimmed = raw.trim().replace("\\n", "\n");
        if (!trimmed.contains("-----BEGIN")) {
            // Support single-line base64-encoded PEM values (handy for K8s Secrets / env vars).
            String decoded = new String(Base64.getMimeDecoder().decode(trimmed), StandardCharsets.UTF_8);
            if (decoded.contains("-----BEGIN")) {
                trimmed = decoded;
            }
        }
        String sanitized = trimmed
                .replace("-----BEGIN " + expectedLabel + "-----", "")
                .replace("-----END " + expectedLabel + "-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(sanitized);
    }
}
