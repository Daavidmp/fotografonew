package com.photographynow.corrections.domain;

/**
 * Ciclo de vida: {@code REQUESTED} → {@code IN_PROGRESS} → {@code COMPLETED}.
 * El alumno puede pasar a {@code CANCELLED} solo mientras nadie la haya cogido.
 */
public enum CorrectionStatus {
    REQUESTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}
