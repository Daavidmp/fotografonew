package com.photographynow.plans.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SubscriptionTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final UUID ANA = UUID.randomUUID();

    private final Plan free = new Plan("FREE", "Gratis", null, null, "EUR", 1, false, false, 0, true);
    private final Plan premium = new Plan("PREMIUM", "Premium", null, null, "EUR", null, true, true, 7, true);

    @Test
    void a_trial_lasts_the_trial_days_of_the_plan() {
        Subscription s = Subscription.startTrial(ANA, premium, BillingInterval.MONTH, NOW, null, null);

        assertThat(s.status()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(s.trialEndsAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(s.currentPeriodEnd()).isEqualTo(s.trialEndsAt());
        assertThat(s.cancelAtPeriodEnd()).isFalse();
    }

    @Test
    void a_paid_subscription_covers_a_whole_calendar_period() {
        assertThat(Subscription.startPaid(ANA, premium, BillingInterval.MONTH, Instant.parse("2026-01-31T00:00:00Z"), null, null)
                .currentPeriodEnd()).isEqualTo(Instant.parse("2026-02-28T00:00:00Z"));
        Subscription yearly = Subscription.startPaid(ANA, premium, BillingInterval.YEAR, NOW, null, null);
        assertThat(yearly.status()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(yearly.trialEndsAt()).isNull();
        assertThat(yearly.currentPeriodEnd()).isEqualTo(Instant.parse("2027-12-15T10:00:00Z"));
    }

    @Test
    void it_is_live_until_the_period_ends() {
        Subscription s = Subscription.startPaid(ANA, premium, BillingInterval.MONTH, NOW, null, null);

        assertThat(s.isLiveAt(NOW)).isTrue();
        assertThat(s.isLiveAt(s.currentPeriodEnd().minusSeconds(1))).isTrue();
        assertThat(s.isLiveAt(s.currentPeriodEnd())).isFalse();
    }

    @Test
    void only_live_statuses_count() {
        Subscription live = Subscription.startPaid(ANA, premium, BillingInterval.MONTH, NOW, null, null);
        for (SubscriptionStatus status : SubscriptionStatus.values()) {
            Subscription s = new Subscription(live.id(), ANA, "PREMIUM", status, BillingInterval.MONTH, null,
                    live.currentPeriodStart(), live.currentPeriodEnd(), false, null, null);
            assertThat(s.isLiveAt(NOW)).isEqualTo(status == SubscriptionStatus.TRIALING
                    || status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.PAST_DUE);
        }
    }

    @Test
    void premium_needs_a_live_subscription_to_a_plan_with_all_lessons() {
        Subscription onPremium = Subscription.startTrial(ANA, premium, BillingInterval.MONTH, NOW, null, null);
        Subscription onFree = Subscription.startPaid(ANA, free, BillingInterval.MONTH, NOW, null, null);

        assertThat(onPremium.grantsPremium(premium, NOW)).isTrue();
        assertThat(onPremium.grantsPremium(premium, NOW.plus(Duration.ofDays(8)))).isFalse();
        assertThat(onFree.grantsPremium(free, NOW)).isFalse();
    }

    @Test
    void the_trial_is_offered_once_and_only_by_plans_that_have_one() {
        assertThat(premium.offersTrialTo(false)).isTrue();
        assertThat(premium.offersTrialTo(true)).isFalse();
        assertThat(free.offersTrialTo(false)).isFalse();
    }

    @Test
    void the_free_plan_cannot_be_purchased() {
        assertThatThrownBy(free::requirePurchasable).isInstanceOf(FreePlanNotPurchasableException.class);
        premium.requirePurchasable();
    }

    @Test
    void a_period_must_end_after_it_starts() {
        assertThatThrownBy(() -> new Subscription(UUID.randomUUID(), ANA, "PREMIUM", SubscriptionStatus.ACTIVE,
                BillingInterval.MONTH, null, NOW, NOW, false, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
