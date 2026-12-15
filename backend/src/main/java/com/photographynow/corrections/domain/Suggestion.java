package com.photographynow.corrections.domain;

/**
 * Un consejo del corrector ("Mueve el encuadre a la derecha"). Puede señalar un punto de la foto.
 * El número que ve la alumna es su posición en la lista.
 *
 * @param location punto de la foto al que se refiere; opcional
 */
public record Suggestion(String title, String detail, Mark location) {

    public static final int MAX_TITLE_LENGTH = 160;
    public static final int MAX_DETAIL_LENGTH = 1000;

    public Suggestion {
        if (title == null || title.isBlank()) {
            throw new InvalidCorrectionException("Cada sugerencia necesita un título");
        }
        title = title.strip();
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new InvalidCorrectionException("El título de la sugerencia no puede superar los " + MAX_TITLE_LENGTH + " caracteres");
        }
        if (detail != null && detail.isBlank()) {
            detail = null;
        }
        if (detail != null) {
            detail = detail.strip();
            if (detail.length() > MAX_DETAIL_LENGTH) {
                throw new InvalidCorrectionException("El detalle de la sugerencia no puede superar los " + MAX_DETAIL_LENGTH + " caracteres");
            }
        }
    }
}
