package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.Suggestion;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CompleteCorrectionPort {

    /**
     * Marca la corrección como completada y guarda las sugerencias, solo si sigue en curso y la lleva ese corrector,
     * de forma atómica. Así, entregarla dos veces (doble toque, reintento de red) no duplica ni pisa nada.
     *
     * @return {@code true} si <b>esta</b> llamada la completó
     */
    boolean completeIfInProgress(CorrectionId id, UUID correctorId, List<Suggestion> suggestions, Crop crop, Instant at);
}
