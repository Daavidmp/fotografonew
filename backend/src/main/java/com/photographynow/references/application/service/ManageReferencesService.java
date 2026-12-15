package com.photographynow.references.application.service;

import com.photographynow.references.application.Actor;
import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.in.ManageReferencesUseCase;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.application.port.out.ReferenceWritePort;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceNotFoundException;
import com.photographynow.references.domain.StaffOnlyException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageReferencesService implements ManageReferencesUseCase {

    private final ReferenceCatalogPort catalog;
    private final ReferenceWritePort write;
    private final Clock clock;

    ManageReferencesService(ReferenceCatalogPort catalog, ReferenceWritePort write, Clock clock) {
        this.catalog = catalog;
        this.write = write;
        this.clock = clock;
    }

    @Override
    public Reference create(Actor actor, Reference.Content content) {
        requireStaff(actor);
        Reference reference = Reference.create(content, clock.instant());
        write.insert(reference);
        return reference;
    }

    @Override
    public Reference update(Actor actor, UUID referenceId, Reference.Content content) {
        requireStaff(actor);
        Reference edited = catalog.findById(referenceId).orElseThrow(ReferenceNotFoundException::new).edit(content);
        if (!write.update(edited)) {
            throw new ReferenceNotFoundException();
        }
        return edited;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reference> listAll(Actor actor, Paging paging) {
        requireStaff(actor);
        return catalog.findAll(paging);
    }

    private static void requireStaff(Actor actor) {
        if (!actor.staff()) {
            throw new StaffOnlyException();
        }
    }
}
