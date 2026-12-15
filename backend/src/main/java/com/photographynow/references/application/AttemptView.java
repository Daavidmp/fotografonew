package com.photographynow.references.application;

import com.photographynow.references.domain.Attempt;

/** Un intento con el título de la referencia y el enlace a la foto ({@code null} si la foto ya no existe). */
public record AttemptView(Attempt attempt, String referenceTitle, PhotoLink photo) {
}
