package com.photographynow.references.application.port.out;

import com.photographynow.references.application.Paging;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectura de referencias. Solo {@link #findById} trae las guías; los listados las dejan vacías. */
public interface ReferenceCatalogPort {

    /** La referencia con sus guías ordenadas, en cualquier estado. */
    Optional<Reference> findById(UUID id);

    /** Referencias PUBLISHED, las más recientes primero; los filtros nulos no filtran. */
    List<Reference> findPublished(ReferenceKind kind, Difficulty difficulty, Paging paging);

    /** Todas, en cualquier estado, las más recientes primero. */
    List<Reference> findAll(Paging paging);

    /** Las referencias PUBLISHED que esa persona tiene en favoritos, la última añadida primero. */
    List<Reference> findFavorites(UUID userId, Paging paging);
}
