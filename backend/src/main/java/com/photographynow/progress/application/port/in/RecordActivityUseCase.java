package com.photographynow.progress.application.port.in;

import java.util.UUID;

/**
 * Puerto público: marca el día de hoy (UTC) como día con actividad, recalcula la racha
 * y, a los 7 días seguidos, concede la insignia STREAK_7. Repetirlo el mismo día no hace nada.
 */
public interface RecordActivityUseCase {

    void recordToday(UUID userId);
}
