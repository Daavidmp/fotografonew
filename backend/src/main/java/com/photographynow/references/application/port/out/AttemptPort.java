package com.photographynow.references.application.port.out;

import com.photographynow.references.application.Paging;
import com.photographynow.references.domain.Attempt;
import java.util.List;
import java.util.UUID;

/** Intentos de recrear una referencia. */
public interface AttemptPort {

    void insert(Attempt attempt);

    /** Los intentos de la persona, los más recientes primero, con el título de la referencia. */
    List<Entry> findByUser(UUID userId, Paging paging);

    record Entry(Attempt attempt, String referenceTitle) {
    }
}
