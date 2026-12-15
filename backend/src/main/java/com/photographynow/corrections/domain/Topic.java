package com.photographynow.corrections.domain;

/**
 * Aspectos de una foto que se pueden pedir mejorar. Coinciden con el catálogo {@code topics}
 * que siembra la migración V9 (la columna {@code correction_topics.topic_code} apunta a él).
 */
public enum Topic {
    FRAMING,
    LIGHT,
    FOCUS,
    COLOR,
    RETOUCH,
    EXPOSURE,
    ISO,
    APERTURE,
    SHUTTER,
    COMPOSITION,
    POSTPRODUCTION
}
