package com.photographynow.challenges.infrastructure.adapter.out.progress;

import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.progress.application.port.in.UserLevelUseCase;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Nivel de una persona: lo pregunta al contexto de progreso por su puerto público de entrada. */
@Component
class ChallengeLevelAdapter implements ChallengeLevelPort {

    private final UserLevelUseCase userLevel;

    ChallengeLevelAdapter(UserLevelUseCase userLevel) {
        this.userLevel = userLevel;
    }

    @Override
    public int levelOf(UUID userId) {
        return userLevel.levelOf(userId);
    }
}
