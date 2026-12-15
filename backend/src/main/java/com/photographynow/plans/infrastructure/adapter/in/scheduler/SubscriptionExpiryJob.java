package com.photographynow.plans.infrastructure.adapter.in.scheduler;

import com.photographynow.plans.application.port.in.ExpireSubscriptionsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Cada hora caduca las suscripciones que terminaron. Requiere {@code @EnableScheduling} en la aplicación. */
@Component
class SubscriptionExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpiryJob.class);

    private final ExpireSubscriptionsUseCase expire;

    SubscriptionExpiryJob(ExpireSubscriptionsUseCase expire) {
        this.expire = expire;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    void run() {
        int expired = expire.expireDue();
        if (expired > 0) {
            log.info("Suscripciones caducadas: {}", expired);
        }
    }
}
