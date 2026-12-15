package com.photographynow.progress.application.port.out;

import com.photographynow.progress.application.Paging;
import com.photographynow.progress.domain.XpEntry;
import java.util.List;
import java.util.UUID;

/** Libro de movimientos de XP. */
public interface XpLedgerPort {

    /** Anota el movimiento; false si ya existía uno igual (persona, origen, id) y por tanto no se suma. Atómico. */
    boolean insert(UUID userId, String sourceType, UUID sourceId, int amount);

    int totalXp(UUID userId);

    /** Más reciente primero. */
    List<XpEntry> page(UUID userId, Paging paging);
}
