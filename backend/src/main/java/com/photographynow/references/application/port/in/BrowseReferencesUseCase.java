package com.photographynow.references.application.port.in;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.ReferenceKind;
import java.util.List;
import java.util.UUID;

/** Catálogo de referencias para el alumnado: solo las publicadas. */
public interface BrowseReferencesUseCase {

    /** Página del catálogo; los filtros nulos no filtran. Las referencias vienen sin guías. */
    List<ReferenceView> list(UUID userId, ReferenceKind kind, Difficulty difficulty, Paging paging);

    /** Detalle con las guías ordenadas. @throws com.photographynow.references.domain.ReferenceNotFoundException si no está publicada */
    ReferenceView get(UUID userId, UUID referenceId);
}
