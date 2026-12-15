package com.photographynow.plans.application.service;

import com.photographynow.plans.application.port.out.CancelSubscriptionPort;
import com.photographynow.plans.application.port.out.ExpireSubscriptionsPort;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.application.port.out.SaveSubscriptionPort;
import com.photographynow.plans.domain.Plan;
import com.photographynow.plans.domain.Subscription;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de planes. */
class PlansTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    final UUID ana = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();

    final MutableClock clock = new MutableClock(START);
    final InMemoryStore store = new InMemoryStore();

    final SubscriptionCreator creator = new SubscriptionCreator(store, store, store, store, clock);
    final StartSubscriptionService start = new StartSubscriptionService(creator);
    final ActivateSubscriptionService activate = new ActivateSubscriptionService(creator);
    final GetMySubscriptionService getMine = new GetMySubscriptionService(store, store, clock);
    final CancelSubscriptionService cancel = new CancelSubscriptionService(store, store, store, clock);
    final ExpireSubscriptionsService expire = new ExpireSubscriptionsService(store, clock);
    final PremiumAccessService access = new PremiumAccessService(store, store, clock);
    final ListPlansService listPlans = new ListPlansService(store);

    PlansTestKit() {
        store.plans.add(new Plan("FREE", "Gratis", null, null, "EUR", 1, false, false, 0, true));
        store.plans.add(new Plan("PREMIUM", "Premium", null, null, "EUR", null, true, true, 7, true));
        store.plans.add(new Plan("PRO", "Pro", 1999, 19999, "EUR", 20, true, true, 0, true));          // sin prueba
        store.plans.add(new Plan("OLD", "Antiguo", null, null, "EUR", null, false, true, 7, false));    // retirado
    }

    static class InMemoryStore implements LoadPlanPort, LoadSubscriptionPort, SaveSubscriptionPort,
            CancelSubscriptionPort, ExpireSubscriptionsPort {

        final List<Plan> plans = new ArrayList<>();
        final List<Subscription> subscriptions = new ArrayList<>();

        @Override
        public List<Plan> findActive() {
            return plans.stream().filter(Plan::active).toList();
        }

        @Override
        public Optional<Plan> findByCode(String code) {
            return plans.stream().filter(p -> p.code().equals(code)).findFirst();
        }

        @Override
        public Optional<Subscription> findLive(UUID userId) {
            return subscriptions.stream().filter(s -> s.userId().equals(userId) && s.status().isLive()).findFirst();
        }

        @Override
        public boolean hadTrial(UUID userId) {
            return subscriptions.stream().anyMatch(s -> s.userId().equals(userId) && s.trialEndsAt() != null);
        }

        @Override
        public boolean insertIfNoLiveOne(Subscription subscription) {
            if (findLive(subscription.userId()).isPresent()) {
                return false;
            }
            subscriptions.add(subscription);
            return true;
        }

        @Override
        public boolean cancelAtPeriodEnd(UUID userId, Instant now) {
            return findLive(userId).filter(s -> s.currentPeriodEnd().isAfter(now)).map(s -> {
                replace(s, withCancel(s));
                return true;
            }).orElse(false);
        }

        @Override
        public int expireDue(Instant now) {
            int count = 0;
            for (Subscription s : List.copyOf(subscriptions)) {
                if (s.status().isLive() && !s.currentPeriodEnd().isAfter(now)
                        && (s.cancelAtPeriodEnd() || s.status() == SubscriptionStatus.TRIALING)) {
                    replace(s, withStatus(s, SubscriptionStatus.EXPIRED));
                    count++;
                }
            }
            return count;
        }

        void replace(Subscription old, Subscription replacement) {
            subscriptions.set(subscriptions.indexOf(old), replacement);
        }

        static Subscription withCancel(Subscription s) {
            return new Subscription(s.id(), s.userId(), s.planCode(), s.status(), s.interval(), s.trialEndsAt(),
                    s.currentPeriodStart(), s.currentPeriodEnd(), true, s.provider(), s.providerSubscriptionId());
        }

        static Subscription withStatus(Subscription s, SubscriptionStatus status) {
            return new Subscription(s.id(), s.userId(), s.planCode(), status, s.interval(), s.trialEndsAt(),
                    s.currentPeriodStart(), s.currentPeriodEnd(), s.cancelAtPeriodEnd(), s.provider(),
                    s.providerSubscriptionId());
        }
    }

    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
