package com.photographynow.plans.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase.Command;
import com.photographynow.plans.domain.AlreadySubscribedException;
import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.FreePlanNotPurchasableException;
import com.photographynow.plans.domain.PaymentNotAvailableException;
import com.photographynow.plans.domain.PlanNotFoundException;
import com.photographynow.plans.domain.Provider;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class StartSubscriptionServiceTest {

    private final PlansTestKit kit = new PlansTestKit();

    @Test
    void a_plan_with_trial_days_starts_a_trial_until_today_plus_those_days() {
        SubscriptionView view = kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);

        assertThat(view.status()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(view.trialEndsAt()).isEqualTo(PlansTestKit.START.plus(Duration.ofDays(7)));
        assertThat(view.currentPeriodEnd()).isEqualTo(view.trialEndsAt());
        assertThat(view.premium()).isTrue();
        assertThat(kit.store.subscriptions).hasSize(1);
    }

    @Test
    void a_second_trial_is_refused_as_payment_required_even_after_the_first_expired() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);
        kit.clock.advance(Duration.ofDays(8));

        assertThatThrownBy(() -> kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH))
                .isInstanceOf(PaymentNotAvailableException.class);
        // La prueba caducada se limpió al intentarlo, y no dejó nada nuevo
        assertThat(kit.store.subscriptions).hasSize(1).allMatch(s -> s.status() == SubscriptionStatus.EXPIRED);
    }

    @Test
    void a_plan_without_trial_needs_payment() {
        assertThatThrownBy(() -> kit.start.start(kit.ana, "PRO", BillingInterval.YEAR))
                .isInstanceOf(PaymentNotAvailableException.class);
        assertThat(kit.store.subscriptions).isEmpty();
    }

    @Test
    void having_a_live_subscription_is_a_conflict_before_anything_else() {
        kit.start.start(kit.ana, "PREMIUM", BillingInterval.MONTH);

        assertThatThrownBy(() -> kit.start.start(kit.ana, "PREMIUM", BillingInterval.YEAR))
                .isInstanceOf(AlreadySubscribedException.class);
        assertThatThrownBy(() -> kit.start.start(kit.ana, "PRO", BillingInterval.YEAR))
                .isInstanceOf(AlreadySubscribedException.class);
    }

    @Test
    void unknown_and_retired_plans_do_not_exist_and_free_is_not_purchasable() {
        assertThatThrownBy(() -> kit.start.start(kit.ana, "NOPE", BillingInterval.MONTH)).isInstanceOf(PlanNotFoundException.class);
        assertThatThrownBy(() -> kit.start.start(kit.ana, "OLD", BillingInterval.MONTH)).isInstanceOf(PlanNotFoundException.class);
        assertThatThrownBy(() -> kit.start.start(kit.ana, "FREE", BillingInterval.MONTH)).isInstanceOf(FreePlanNotPurchasableException.class);
    }

    @Test
    void an_activation_with_confirmed_payment_is_active_for_a_whole_period() {
        SubscriptionView view = kit.activate.activate(new Command(kit.ana, "PRO", BillingInterval.YEAR, Provider.STRIPE, "sub_1"));

        assertThat(view.status()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(view.currentPeriodEnd()).isEqualTo(java.time.Instant.parse("2027-12-15T10:00:00Z"));
        assertThat(kit.store.subscriptions.get(0).providerSubscriptionId()).isEqualTo("sub_1");
    }

    @Test
    void an_activation_respects_the_single_trial_and_the_single_live_subscription() {
        // La primera vez, el plan con prueba empieza por la prueba...
        assertThat(kit.activate.activate(new Command(kit.ana, "PREMIUM", BillingInterval.MONTH, Provider.STRIPE, "sub_1")).status())
                .isEqualTo(SubscriptionStatus.TRIALING);
        // ...no puede haber dos vigentes...
        assertThatThrownBy(() -> kit.activate.activate(new Command(kit.ana, "PRO", BillingInterval.MONTH, null, null)))
                .isInstanceOf(AlreadySubscribedException.class);
        // ...y quien ya usó su prueba, al reactivar, paga de verdad.
        kit.clock.advance(Duration.ofDays(8));
        assertThat(kit.activate.activate(new Command(kit.ana, "PREMIUM", BillingInterval.MONTH, Provider.STRIPE, "sub_2")).status())
                .isEqualTo(SubscriptionStatus.ACTIVE);
    }
}
