package com.photographynow.plans.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase.Command;
import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.NoLiveSubscriptionException;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Ver, cancelar, caducar y consultar el plan: lo que ocurre con una suscripción ya empezada. */
class SubscriptionLifecycleServiceTest {

    private final PlansTestKit kit = new PlansTestKit();

    @Test
    void without_a_subscription_i_get_the_free_plan_not_an_error() {
        SubscriptionView view = kit.getMine.get(kit.ana);

        assertThat(view.planCode()).isEqualTo("FREE");
        assertThat(view.id()).isNull();
        assertThat(view.status()).isNull();
        assertThat(view.premium()).isFalse();
        assertThat(view.monthlyCorrectionQuota()).isEqualTo(1);
    }

    @Test
    void with_a_live_subscription_i_get_it() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);

        SubscriptionView view = kit.getMine.get(kit.ana);
        assertThat(view.planCode()).isEqualTo("PREMIUM");
        assertThat(view.status()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(view.premium()).isTrue();
        assertThat(view.monthlyCorrectionQuota()).isNull();
        assertThat(kit.getMine.get(kit.luis).planCode()).isEqualTo("FREE");
    }

    @Test
    void a_lapsed_subscription_that_the_job_has_not_expired_yet_already_shows_as_free() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);
        kit.clock.advance(Duration.ofDays(8));

        assertThat(kit.getMine.get(kit.ana).planCode()).isEqualTo("FREE");
    }

    @Test
    void cancelling_keeps_it_live_until_the_period_ends_and_is_idempotent() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);

        SubscriptionView first = kit.cancel.cancel(kit.ana);
        SubscriptionView second = kit.cancel.cancel(kit.ana);

        assertThat(first.cancelAtPeriodEnd()).isTrue();
        assertThat(second).isEqualTo(first);
        assertThat(first.status()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(first.premium()).isTrue();
    }

    @Test
    void cancelling_without_a_live_subscription_is_not_found() {
        assertThatThrownBy(() -> kit.cancel.cancel(kit.ana)).isInstanceOf(NoLiveSubscriptionException.class);

        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);
        kit.clock.advance(Duration.ofDays(8));
        assertThatThrownBy(() -> kit.cancel.cancel(kit.ana)).isInstanceOf(NoLiveSubscriptionException.class);
    }

    @Test
    void the_job_expires_finished_trials_and_cancelled_subscriptions_but_not_renewable_ones() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);                                  // prueba
        kit.activate.activate(new Command(kit.luis, "PRO", BillingInterval.MONTH, null, null));       // de pago, se renueva
        var marta = java.util.UUID.randomUUID();
        kit.activate.activate(new Command(marta, "PRO", BillingInterval.MONTH, null, null));
        kit.cancel.cancel(marta);                                                                      // de pago, cancelada

        assertThat(kit.expire.expireDue()).isZero();                                                   // aún no ha terminado nada
        kit.clock.advance(Duration.ofDays(8));
        assertThat(kit.expire.expireDue()).isEqualTo(1);                                               // la prueba
        kit.clock.advance(Duration.ofDays(30));
        assertThat(kit.expire.expireDue()).isEqualTo(1);                                               // la cancelada
        assertThat(kit.expire.expireDue()).isZero();                                                   // y no se repite

        assertThat(kit.store.findLive(kit.luis)).isPresent();                                          // la que se renueva sigue
        assertThat(kit.store.findLive(kit.ana)).isEmpty();
        assertThat(kit.store.findLive(marta)).isEmpty();
    }

    @Test
    void premium_and_quota_follow_the_live_subscription_and_fall_back_to_free() {
        assertThat(kit.access.hasPremium(kit.ana)).isFalse();
        assertThat(kit.access.monthlyCorrectionQuota(kit.ana)).contains(1);

        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);
        assertThat(kit.access.hasPremium(kit.ana)).isTrue();
        assertThat(kit.access.monthlyCorrectionQuota(kit.ana)).isEmpty();                              // sin límite

        kit.activate.activate(new Command(kit.luis, "PRO", BillingInterval.MONTH, null, null));
        assertThat(kit.access.monthlyCorrectionQuota(kit.luis)).isEqualTo(Optional.of(20));

        kit.clock.advance(Duration.ofDays(8));                                                         // caduca la prueba de Ana
        assertThat(kit.access.hasPremium(kit.ana)).isFalse();
        assertThat(kit.access.monthlyCorrectionQuota(kit.ana)).contains(1);
    }

    @Test
    void listing_returns_only_active_plans() {
        assertThat(kit.listPlans.list()).extracting("code").containsExactly("FREE", "PREMIUM", "PRO");
    }
}
