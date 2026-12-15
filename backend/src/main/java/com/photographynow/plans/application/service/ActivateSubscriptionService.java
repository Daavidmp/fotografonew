package com.photographynow.plans.application.service;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ActivateSubscriptionService implements ActivateSubscriptionUseCase {

    private final SubscriptionCreator creator;

    ActivateSubscriptionService(SubscriptionCreator creator) {
        this.creator = creator;
    }

    @Override
    public SubscriptionView activate(Command command) {
        return creator.create(command, true);
    }
}
