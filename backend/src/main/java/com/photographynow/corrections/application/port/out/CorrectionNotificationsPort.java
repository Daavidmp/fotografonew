package com.photographynow.corrections.application.port.out;

import java.util.UUID;

/** Avisos a la alumna sobre el avance de su corrección. Nunca debe hacer fallar la corrección. */
public interface CorrectionNotificationsPort {

    void accepted(UUID studentId, UUID correctionId);

    void completed(UUID studentId, UUID correctionId);
}
