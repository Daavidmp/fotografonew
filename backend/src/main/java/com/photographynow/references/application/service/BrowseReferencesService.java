package com.photographynow.references.application.service;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.application.port.in.BrowseReferencesUseCase;
import com.photographynow.references.application.port.out.FavoritePort;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import com.photographynow.references.domain.ReferenceNotFoundException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BrowseReferencesService implements BrowseReferencesUseCase {

    private final ReferenceCatalogPort catalog;
    private final FavoritePort favorites;

    BrowseReferencesService(ReferenceCatalogPort catalog, FavoritePort favorites) {
        this.catalog = catalog;
        this.favorites = favorites;
    }

    @Override
    public List<ReferenceView> list(UUID userId, ReferenceKind kind, Difficulty difficulty, Paging paging) {
        return withFavorites(userId, catalog.findPublished(kind, difficulty, paging));
    }

    @Override
    public ReferenceView get(UUID userId, UUID referenceId) {
        Reference reference = catalog.findById(referenceId).filter(Reference::isPublished)
                .orElseThrow(ReferenceNotFoundException::new);
        return withFavorites(userId, List.of(reference)).get(0);
    }

    /** Marca las favoritas de la página con una sola consulta. */
    private List<ReferenceView> withFavorites(UUID userId, List<Reference> page) {
        if (page.isEmpty()) {
            return List.of();
        }
        Set<UUID> mine = favorites.favoriteIds(userId, page.stream().map(Reference::id).toList());
        return page.stream().map(r -> new ReferenceView(r, mine.contains(r.id()))).toList();
    }
}
