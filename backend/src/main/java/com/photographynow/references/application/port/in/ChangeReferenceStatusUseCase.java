package com.photographynow.references.application.port.in;

import com.photographynow.references.application.Actor;
import java.util.UUID;

/** Publicar y archivar referencias (solo instructor o administrador). */
public interface ChangeReferenceStatusUseCase {

    /** Pasa de borrador a publicada. @throws com.photographynow.references.domain.ReferenceStateException si no era borrador */
    void publish(Actor actor, UUID referenceId);

    /** Archiva una referencia borrador o publicada. @throws com.photographynow.references.domain.ReferenceStateException si ya estaba archivada */
    void archive(Actor actor, UUID referenceId);
}
