package com.example.product_service.service;

import java.text.Normalizer;
import java.util.Locale;

final class SlugUtil {

    private SlugUtil() {
    }

    static String toSlug(String raw, String fallbackName) {
        String source = (raw != null && !raw.isBlank()) ? raw : fallbackName;
        if (source == null) {
            return "";
        }
        String normalized = Normalizer.normalize(source.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized;
    }
}
