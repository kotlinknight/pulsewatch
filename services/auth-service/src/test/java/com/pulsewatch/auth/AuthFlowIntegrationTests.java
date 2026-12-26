package com.pulsewatch.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthFlowIntegrationTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void registerServesValidJwtVerifiableWithPublicJwksOnly() throws Exception {
        String email = uniqueEmail("register");
        String slug = uniqueSlug("acme");

        MvcTestResult regResult = mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "StrongPassword123!",
                          "fullName": "Alice Tester",
                          "workspaceName": "Acme Corp",
                          "workspaceSlug": "%s"
                        }
                        """.formatted(email, slug))
                .exchange();

        assertThat(regResult).hasStatus(HttpStatus.CREATED);
        assertThat(regResult).bodyJson().extractingPath("$.tokenType").isEqualTo("Bearer");
        assertThat(regResult).bodyJson().extractingPath("$.user.email").isEqualTo(email);
        assertThat(regResult).bodyJson().extractingPath("$.workspaces[0].slug").isEqualTo(slug);
        assertThat(regResult).bodyJson().extractingPath("$.workspaces[0].role").isEqualTo("OWNER");

        String accessToken = extractString(regResult, "$.accessToken");
        String refreshToken = extractString(regResult, "$.refreshToken");
        assertThat(accessToken).isNotBlank();
        assertThat(refreshToken).isNotBlank();

        // Fetch public JWKS and ensure NO private key exponent ("d") is exposed.
        MvcTestResult jwksResult = mvc.get().uri("/api/auth/.well-known/jwks.json").exchange();
        assertThat(jwksResult).hasStatusOk();
        String jwksJson = jwksResult.getResponse().getContentAsString();
        assertThat(jwksJson).doesNotContain("\"d\":");

        JWKSet parsedSet = JWKSet.parse(jwksJson);
        assertThat(parsedSet.getKeys()).hasSize(1);
        RSAKey publicKey = (RSAKey) parsedSet.getKeys().getFirst();
        assertThat(publicKey.isPrivate()).isFalse();

        // Independently verify the access token signature and claims using ONLY the JWKS public key.
        Jwt decoded = NimbusJwtDecoder.withPublicKey(publicKey.toRSAPublicKey()).build().decode(accessToken);
        assertThat(decoded.getClaimAsString("email")).isEqualTo(email);
        assertThat(decoded.getClaimAsString("iss")).isEqualTo("pulsewatch-auth");
        @SuppressWarnings("unchecked")
        List<Map<String, String>> workspaces = decoded.getClaim("workspaces");
        assertThat(workspaces).hasSize(1);
        assertThat(workspaces.getFirst()).containsEntry("slug", slug).containsEntry("role", "OWNER");
    }

    @Test
    void registerRejectsDuplicateEmailAndInvalidPayload() {
        String email = uniqueEmail("dup");

        assertThat(mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "StrongPassword123!",
                          "fullName": "Bob"
                        }
                        """.formatted(email)))
                .hasStatus(HttpStatus.CREATED);

        assertThat(mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "StrongPassword123!",
                          "fullName": "Bob Again"
                        }
                        """.formatted(email.toUpperCase())))
                .hasStatus(HttpStatus.CONFLICT);

        assertThat(mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "not-an-email",
                          "password": "short",
                          "fullName": ""
                        }
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors").isNotNull();
    }

    @Test
    void loginMeAndWorkspaceCreationWorkEndToEnd() {
        String email = uniqueEmail("login");
        String firstSlug = uniqueSlug("first");
        String secondSlug = uniqueSlug("second");

        assertThat(mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "ValidPassword1!",
                          "fullName": "Carol",
                          "workspaceSlug": "%s"
                        }
                        """.formatted(email, firstSlug)))
                .hasStatus(HttpStatus.CREATED);

        // Wrong password -> 401
        assertThat(mvc.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "WrongPassword!"
                        }
                        """.formatted(email)))
                .hasStatus(HttpStatus.UNAUTHORIZED);

        // Valid login -> 200
        MvcTestResult loginResult = mvc.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "ValidPassword1!"
                        }
                        """.formatted(email))
                .exchange();
        assertThat(loginResult).hasStatusOk();
        String accessToken = extractString(loginResult, "$.accessToken");

        // /me without token -> 401
        assertThat(mvc.get().uri("/api/auth/me")).hasStatus(HttpStatus.UNAUTHORIZED);

        // /me with bearer token -> 200
        assertThat(mvc.get().uri("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .hasStatusOk()
                .bodyJson().extractingPath("$.user.email").isEqualTo(email);

        // Create second workspace -> 201 and returned token carries both workspaces
        MvcTestResult wsResult = mvc.post().uri("/api/auth/workspaces")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Second Team",
                          "slug": "%s"
                        }
                        """.formatted(secondSlug))
                .exchange();
        assertThat(wsResult).hasStatus(HttpStatus.CREATED);
        assertThat(wsResult).bodyJson().extractingPath("$.workspace.slug").isEqualTo(secondSlug);
        assertThat(wsResult).bodyJson().extractingPath("$.workspaces.length()").isEqualTo(2);

        // Duplicate explicit slug -> 409
        assertThat(mvc.post().uri("/api/auth/workspaces")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Duplicate Slug",
                          "slug": "%s"
                        }
                        """.formatted(secondSlug)))
                .hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void refreshRotatesTokenAndLogoutRevokesIt() {
        String email = uniqueEmail("refresh");

        MvcTestResult regResult = mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "ValidPassword1!",
                          "fullName": "Dave"
                        }
                        """.formatted(email))
                .exchange();
        assertThat(regResult).hasStatus(HttpStatus.CREATED);
        String refresh1 = extractString(regResult, "$.refreshToken");

        // Rotate refresh1 -> refresh2
        MvcTestResult rotated = mvc.post().uri("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "refreshToken": "%s" }
                        """.formatted(refresh1))
                .exchange();
        assertThat(rotated).hasStatusOk();
        String refresh2 = extractString(rotated, "$.refreshToken");
        assertThat(refresh2).isNotEqualTo(refresh1);

        // Replaying old refresh1 must fail with 401
        assertThat(mvc.post().uri("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "refreshToken": "%s" }
                        """.formatted(refresh1)))
                .hasStatus(HttpStatus.UNAUTHORIZED);

        // Logout revokes refresh2
        assertThat(mvc.post().uri("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "refreshToken": "%s" }
                        """.formatted(refresh2)))
                .hasStatus(HttpStatus.NO_CONTENT);

        // Refreshing with revoked refresh2 must fail with 401
        assertThat(mvc.post().uri("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "refreshToken": "%s" }
                        """.formatted(refresh2)))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static String extractString(MvcTestResult result, String path) {
        Object value = com.jayway.jsonpath.JsonPath.read(getBody(result), path);
        return value.toString();
    }

    private static String getBody(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private static String uniqueSlug(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
