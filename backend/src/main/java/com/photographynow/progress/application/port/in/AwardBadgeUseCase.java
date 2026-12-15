package com.photographynow.progress.application.port.in;

import java.util.UUID;

/** Puerto público: concede una insignia. Devuelve true solo si se concedió ahora; false si ya la tenía o el código no existe. */
public interface AwardBadgeUseCase {

    boolean award(UUID userId, String badgeCode);
}
