package com.elementaryschool.graduation_album.security.oauth;

import java.util.LinkedHashMap;
import java.util.Map;

final class OAuth2AttributeUtils {

    private OAuth2AttributeUtils() {
    }

    static String text(Object value) {
        if (!(value instanceof String text)) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String identifier(Object value) {
        if (value instanceof Number number) {
            return number.toString();
        }
        return text(value);
    }

    static Map<String, Object> map(Object value) {
        if (!(value instanceof Map<?, ?> rawMap)) {
            return Map.of();
        }

        Map<String, Object> attributes = new LinkedHashMap<>();
        rawMap.forEach((key, nestedValue) -> {
            if (key instanceof String stringKey) {
                attributes.put(stringKey, nestedValue);
            }
        });
        return attributes;
    }
}
