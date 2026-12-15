package com.photographynow.references.application.port.out;

import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceStatus;
import java.util.Set;
import java.util.UUID;

/** Escritura de referencias. */
public interface ReferenceWritePort {

    void insert(Reference reference);

    /** Reemplaza el contenido y las guías (no toca el estado). {@code false} si la referencia no existe. */
    boolean update(Reference reference);

    /**
     * Cambio de estado atómico: solo si la referencia está ahora en alguno de {@code allowedFrom}. {@code false}
     * si no existe o estaba en otro estado (el caso de uso decide cuál de las dos cosas era).
     */
    boolean transition(UUID id, Set<ReferenceStatus> allowedFrom, ReferenceStatus to);
}
