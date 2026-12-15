package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.Topic;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Pedir que se corrija una foto propia. */
public interface RequestCorrectionUseCase {

    /**
     * @throws com.photographynow.corrections.domain.PhotoNotAvailableException si la foto no existe, está borrada o no es suya
     * @throws com.photographynow.corrections.domain.InvalidCorrectionException si hay más de 3 marcas, la nota es larguísima, etc.
     */
    Correction request(Command command);

    /** {@code topics} puede estar vacío ("no lo sé"); {@code marks}, hasta 3; {@code note}, opcional. */
    record Command(UUID studentId, UUID photoId, Set<Topic> topics, List<Mark> marks, String note) {
    }
}
