package com.pulsewatch.auth.service;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.function.Predicate;

final class SlugGenerator {

    private static final int MAX_SLUG_LENGTH = 64;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SlugGenerator() {
    }

    static String generateUniqueSlug(String name, Predicate<String> existsBySlug) {
        String base = slugify(name);
        if (!existsBySlug.test(base)) {
            return base;
        }
        String prefix = base.length() > MAX_SLUG_LENGTH - 5 ? base.substring(0, MAX_SLUG_LENGTH - 5) : base;
        prefix = prefix.replaceAll("-+$", "");
        if (prefix.isEmpty()) {
            prefix = "workspace";
        }
        byte[] suffixBytes = new byte[2];
        for (int attempt = 0; attempt < 20; attempt++) {
            RANDOM.nextBytes(suffixBytes);
            String candidate = prefix + "-" + HexFormat.of().formatHex(suffixBytes);
            if (!existsBySlug.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique workspace slug");
    }

    static String slugify(String input) {
        String slug = input == null ? "" : input.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("-+$", "");
        }
        if (slug.length() < 3) {
            return slug.isEmpty() ? "workspace" : slug + "-ws";
        }
        return slug;
    }
}
