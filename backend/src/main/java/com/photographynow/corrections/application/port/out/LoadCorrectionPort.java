package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoadCorrectionPort {

    Optional<Correction> findById(CorrectionId id);

    /** Las de una alumna, de la más reciente a la más antigua. */
    List<Correction> findByStudent(UUID studentId, Paging paging);

    /** Las que están sin coger, de la más antigua a la más reciente, sin las de {@code excludingStudent}. */
    List<Correction> findOpen(UUID excludingStudent, Paging paging);
}
