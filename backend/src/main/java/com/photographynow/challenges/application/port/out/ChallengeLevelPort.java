package com.photographynow.challenges.application.port.out;

import java.util.UUID;

/** El nivel de una persona; lo calcula el contexto de progreso. */
public interface ChallengeLevelPort {

    int levelOf(UUID userId);
}
