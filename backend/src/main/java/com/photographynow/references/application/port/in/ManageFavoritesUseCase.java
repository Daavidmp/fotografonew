package com.photographynow.references.application.port.in;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.ReferenceView;
import java.util.List;
import java.util.UUID;

/** Favoritos de cada persona. */
public interface ManageFavoritesUseCase {

    /** Idempotente. @throws com.photographynow.references.domain.ReferenceNotFoundException si no está publicada */
    void add(UUID userId, UUID referenceId);

    /** Idempotente: quitar algo que no estaba (o que ya no existe) no es un error. */
    void remove(UUID userId, UUID referenceId);

    /** Mis favoritas publicadas, la última añadida primero (sin guías). */
    List<ReferenceView> list(UUID userId, Paging paging);
}
