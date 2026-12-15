package com.photographynow.plans.application.service;

import com.photographynow.plans.application.port.in.ExpireSubscriptionsUseCase;
import com.photographynow.plans.application.port.out.ExpireSubscriptionsPort;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ExpireSubscriptionsService implements ExpireSubscriptionsUseCase {

    private final ExpireSubscriptionsPort expireSubscriptions;
    private final Clock clock;

    ExpireSubscriptionsService(ExpireSubscriptionsPort expireSubscriptions, Clock clock) {
        this.expireSubscriptions = expireSubscriptions;
        this.clock = clock;
    }

    @Override
    public int expireDue() {
        return expireSubscriptions.expireDue(clock.instant());
    }
}
