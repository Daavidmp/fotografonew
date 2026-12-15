package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.domain.CorrectionId;
import java.util.UUID;

public interface CancelCorrectionPort {

    /**
     * Cancela solo si la corrección es de esa alumna y sigue sin coger, de forma atómica.
     * Compite con {@link AssignCorrectorPort}: si un corrector la coge justo antes, esta devuelve {@code false}.
     */
    boolean cancelIfRequested(CorrectionId id, UUID studentId);
}
