package com.photographynow.references.application.service;

import com.photographynow.references.application.Actor;
import com.photographynow.references.application.port.in.ChangeReferenceStatusUseCase;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.application.port.out.ReferenceWritePort;
import com.photographynow.references.domain.ReferenceNotFoundException;
import com.photographynow.references.domain.ReferenceStateException;
import com.photographynow.references.domain.ReferenceStatus;
import com.photographynow.references.domain.StaffOnlyException;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ChangeReferenceStatusService implements ChangeReferenceStatusUseCase {

    private final ReferenceWritePort write;
    private final ReferenceCatalogPort catalog;

    ChangeReferenceStatusService(ReferenceWritePort write, ReferenceCatalogPort catalog) {
        this.write = write;
        this.catalog = catalog;
    }

    @Override
    public void publish(Actor actor, UUID referenceId) {
        change(actor, referenceId, Set.of(ReferenceStatus.DRAFT), ReferenceStatus.PUBLISHED, "Solo se puede publicar un borrador");
    }

    @Override
    public void archive(Actor actor, UUID referenceId) {
        change(actor, referenceId, Set.of(ReferenceStatus.DRAFT, ReferenceStatus.PUBLISHED), ReferenceStatus.ARCHIVED,
                "La referencia ya estaba archivada");
    }

    private void change(Actor actor, UUID id, Set<ReferenceStatus> from, ReferenceStatus to, String conflict) {
        if (!actor.staff()) {
            throw new StaffOnlyException();
        }
        if (!write.transition(id, from, to)) {
            // El UPDATE condicional no cambió nada: o no existe, o estaba en otro estado
            if (catalog.findById(id).isEmpty()) {
                throw new ReferenceNotFoundException();
            }
            throw new ReferenceStateException(conflict);
        }
    }
}
