package com.photographynow.progress.application.port.in;

import java.util.UUID;

/** Puerto público: el nivel actual de una persona (1 si aún no tiene XP). No lanza excepciones. */
public interface UserLevelUseCase {

    int levelOf(UUID userId);
}
