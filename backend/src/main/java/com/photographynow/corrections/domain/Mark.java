package com.photographynow.corrections.domain;

/**
 * Punto que el alumno marca tocando la foto: dónde quiere que mire el corrector.
 * Las coordenadas son porcentajes (0-100) del ancho y alto, para que valgan sea cual sea el tamaño de pantalla.
 */
public record Mark(double x, double y) {

    public Mark {
        if (!inRange(x) || !inRange(y)) {
            throw new InvalidCorrectionException("Las marcas deben estar dentro de la foto (entre 0 y 100)");
        }
    }

    private static boolean inRange(double value) {
        return Double.isFinite(value) && value >= 0 && value <= 100;
    }
}
