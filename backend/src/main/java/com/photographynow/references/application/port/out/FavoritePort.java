package com.photographynow.references.application.port.out;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** Referencias favoritas de cada persona. */
public interface FavoritePort {

    /** Añade a favoritos; si ya estaba, no hace nada. */
    void add(UUID userId, UUID referenceId);

    /** Quita de favoritos; si no estaba, no hace nada. */
    void remove(UUID userId, UUID referenceId);

    /** De entre {@code referenceIds}, las que esa persona tiene en favoritos. */
    Set<UUID> favoriteIds(UUID userId, Collection<UUID> referenceIds);
}
