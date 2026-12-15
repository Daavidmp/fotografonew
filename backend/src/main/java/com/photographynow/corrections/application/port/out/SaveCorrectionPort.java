package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.domain.Correction;

public interface SaveCorrectionPort {

    /** Guarda una corrección nueva. */
    Correction save(Correction correction);
}
