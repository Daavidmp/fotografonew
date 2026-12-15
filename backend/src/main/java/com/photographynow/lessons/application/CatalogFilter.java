package com.photographynow.lessons.application;

import com.photographynow.lessons.domain.Level;
import java.util.Locale;

/** Filtros opcionales del catálogo. Los vacíos se convierten en null. */
public record CatalogFilter(String topic, Level level, String text) {

    private static final int MAX_TEXT = 100;

    public CatalogFilter {
        topic = topic == null || topic.isBlank() ? null : topic.strip().toUpperCase(Locale.ROOT);
        text = text == null || text.isBlank() ? null : text.strip();
        if (text != null && text.length() > MAX_TEXT) {
            text = text.substring(0, MAX_TEXT);
        }
    }

    public static CatalogFilter none() {
        return new CatalogFilter(null, null, null);
    }
}
