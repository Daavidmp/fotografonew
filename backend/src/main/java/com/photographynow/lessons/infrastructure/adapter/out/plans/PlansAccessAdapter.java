package com.photographynow.lessons.infrastructure.adapter.out.plans;

import com.photographynow.lessons.application.port.out.LessonAccessPort;
import com.photographynow.plans.application.port.in.PremiumAccessUseCase;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Único punto donde las clases tocan el contexto de planes, y solo con su consulta pública. */
@Component("lessonsPlansAccessAdapter")   // nombre propio: evita choques con adaptadores de otros contextos
class PlansAccessAdapter implements LessonAccessPort {

    private final PremiumAccessUseCase premiumAccess;

    PlansAccessAdapter(PremiumAccessUseCase premiumAccess) {
        this.premiumAccess = premiumAccess;
    }

    @Override
    public boolean hasPremium(UUID userId) {
        return premiumAccess.hasPremium(userId);
    }
}
