package com.syscom.car.carshop.adapter.in.security;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class JwtAudienceUtils {

    private JwtAudienceUtils() {
    }

    public static boolean matchesClientId(String clientId, String tokenAudience) {
        String normalizedClientId = normalizeForComparison(clientId);
        if (normalizedClientId == null) {
            return false;
        }

        for (String audience : parseAudiences(tokenAudience)) {
            String normalizedAudience = normalizeForComparison(audience);
            if (normalizedAudience != null && normalizedAudience.equals(normalizedClientId)) {
                return true;
            }
        }

        return false;
    }

    public static List<String> parseAudiences(String tokenAudience) {
        String cleaned = trimToNull(tokenAudience);
        if (cleaned == null) {
            return List.of();
        }

        if (cleaned.startsWith("[") && cleaned.endsWith("]") && cleaned.length() >= 2) {
            cleaned = cleaned.substring(1, cleaned.length() - 1).trim();
        }
        if (cleaned.isEmpty()) {
            return List.of();
        }

        List<String> audiences = new ArrayList<>();
        String[] parts = cleaned.split(",");
        for (String part : parts) {
            String normalized = trimToNull(stripWrappingQuotes(part));
            if (normalized != null) {
                audiences.add(normalized);
            }
        }
        return audiences;
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String stripWrappingQuotes(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null || trimmed.length() < 2) {
            return trimmed;
        }

        char first = trimmed.charAt(0);
        char last = trimmed.charAt(trimmed.length() - 1);
        if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String normalizeForComparison(String value) {
        String cleaned = trimToNull(value);
        return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
    }
}
