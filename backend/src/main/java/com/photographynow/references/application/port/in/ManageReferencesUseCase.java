package com.photographynow.references.application.port.in;

import com.photographynow.references.application.Actor;
import com.photographynow.references.application.Paging;
import com.photographynow.references.domain.Reference;
import java.util.List;
import java.util.UUID;

/** Gestión de referencias (solo instructor o administrador; si no, {@code StaffOnlyException}). */
public interface ManageReferencesUseCase {

    /** Crea una referencia en borrador. */
    Reference create(Actor actor, Reference.Content content);

    /** Reemplaza el contenido y todas las guías. @throws com.photographynow.references.domain.ReferenceNotFoundException si no existe */
    Reference update(Actor actor, UUID referenceId, Reference.Content content);

    /** Todas las referencias, en cualquier estado. */
    List<Reference> listAll(Actor actor, Paging paging);
}
