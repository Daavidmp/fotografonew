package com.photographynow.corrections.application;

import com.photographynow.corrections.domain.Correction;
import java.util.Optional;

/** Una corrección junto con el enlace temporal a su foto (vacío si la foto ya no existe). */
public record CorrectionView(Correction correction, Optional<PhotoLink> photo) {
}
