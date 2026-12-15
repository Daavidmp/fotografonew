package com.photographynow.corrections.domain;

/**
 * Recorte que sugiere el corrector, como un rectángulo dentro de la foto. Todo en porcentajes del ancho y del alto,
 * con el origen en la esquina superior izquierda. Tiene que caber dentro de la foto.
 */
public record Crop(double x, double y, double width, double height) {

    private static final double TOLERANCE = 1e-9;

    public Crop {
        if (!finite(x, y, width, height)) {
            throw new InvalidCorrectionException("El recorte no es válido");
        }
        if (x < 0 || y < 0 || x > 100 || y > 100 || width <= 0 || height <= 0
                || x + width > 100 + TOLERANCE || y + height > 100 + TOLERANCE) {
            throw new InvalidCorrectionException("El recorte debe estar dentro de la foto (porcentajes entre 0 y 100)");
        }
    }

    private static boolean finite(double... values) {
        for (double v : values) {
            if (!Double.isFinite(v)) {
                return false;
            }
        }
        return true;
    }
}
