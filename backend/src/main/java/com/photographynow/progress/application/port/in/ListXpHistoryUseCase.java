package com.photographynow.progress.application.port.in;

import com.photographynow.progress.application.Paging;
import com.photographynow.progress.domain.XpEntry;
import java.util.List;
import java.util.UUID;

/** El libro de movimientos de XP, del más reciente al más antiguo. */
public interface ListXpHistoryUseCase {

    List<XpEntry> list(UUID userId, Paging paging);
}
