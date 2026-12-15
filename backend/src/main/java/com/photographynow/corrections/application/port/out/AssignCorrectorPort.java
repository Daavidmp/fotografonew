package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.domain.CorrectionId;
import java.time.Instant;
import java.util.UUID;

public interface AssignCorrectorPort {

    /**
     * Asigna el corrector solo si la corrección sigue sin coger, en una única operación atómica.
     *
     * @return {@code true} si <b>esta</b> llamada la asignó. Si dos correctores la cogen a la vez, solo uno recibe {@code true}.
     */
    boolean assignIfRequested(CorrectionId id, UUID correctorId, Instant at);
}
