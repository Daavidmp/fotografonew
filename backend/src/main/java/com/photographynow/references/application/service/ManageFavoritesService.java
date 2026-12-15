package com.photographynow.references.application.service;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.application.port.in.ManageFavoritesUseCase;
import com.photographynow.references.application.port.out.FavoritePort;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageFavoritesService implements ManageFavoritesUseCase {

    private final ReferenceCatalogPort catalog;
    private final FavoritePort favorites;

    ManageFavoritesService(ReferenceCatalogPort catalog, FavoritePort favorites) {
        this.catalog = catalog;
        this.favorites = favorites;
    }

    @Override
    public void add(UUID userId, UUID referenceId) {
        catalog.findById(referenceId).filter(Reference::isPublished).orElseThrow(ReferenceNotFoundException::new);
        favorites.add(userId, referenceId);
    }

    @Override
    public void remove(UUID userId, UUID referenceId) {
        favorites.remove(userId, referenceId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceView> list(UUID userId, Paging paging) {
        // todas las devueltas son favoritas por definición
        return catalog.findFavorites(userId, paging).stream().map(r -> new ReferenceView(r, true)).toList();
    }
}
