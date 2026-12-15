package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.ChallengeView;
import java.util.UUID;

/** El reto del día. */
public interface GetDailyChallengeUseCase {

    /**
     * El elegido para hoy (UTC) o, si nadie ha elegido, uno de los publicados y desbloqueados, siempre el mismo
     * durante todo el día. @throws com.photographynow.challenges.domain.ChallengeNotFoundException si no hay ninguno
     */
    ChallengeView today(UUID userId);
}
