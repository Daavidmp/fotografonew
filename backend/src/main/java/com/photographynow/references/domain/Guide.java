package com.photographynow.references.domain;

/** Una guía de "cómo recrearlo". Su posición es el orden en la lista de la referencia (empieza en 1). */
public record Guide(GuideAspect aspect, String body) {

    public static final int MAX_BODY = 2000;

    public Guide {
        if (aspect == null) {
            throw new InvalidReferenceException("El aspecto de una guía es obligatorio");
        }
        if (body == null || body.isBlank() || body.strip().length() > MAX_BODY) {
            throw new InvalidReferenceException("El texto de una guía es obligatorio y admite hasta " + MAX_BODY + " caracteres");
        }
        body = body.strip();
    }
}
