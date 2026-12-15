package com.photographynow.plans.infrastructure.adapter.out.persistence;

import com.photographynow.plans.application.port.out.CancelSubscriptionPort;
import com.photographynow.plans.application.port.out.ExpireSubscriptionsPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.application.port.out.SaveSubscriptionPort;
import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.Provider;
import com.photographynow.plans.domain.Subscription;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** SQL explícito: cada cambio de estado es un único UPDATE/INSERT condicional, atómico en PostgreSQL. */
@Component
class SubscriptionPersistenceAdapter
        implements LoadSubscriptionPort, SaveSubscriptionPort, CancelSubscriptionPort, ExpireSubscriptionsPort {

    private static final String LIVE = "status IN ('TRIALING', 'ACTIVE', 'PAST_DUE')";

    private static final RowMapper<Subscription> MAPPER = (rs, i) -> {
        String provider = rs.getString("provider");
        return new Subscription(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class),
                rs.getString("plan_code"), SubscriptionStatus.valueOf(rs.getString("status")),
                BillingInterval.valueOf(rs.getString("billing_interval")),
                toInstant(rs.getObject("trial_ends_at", OffsetDateTime.class)),
                toInstant(rs.getObject("current_period_start", OffsetDateTime.class)),
                toInstant(rs.getObject("current_period_end", OffsetDateTime.class)),
                rs.getBoolean("cancel_at_period_end"),
                provider == null ? null : Provider.valueOf(provider), rs.getString("provider_subscription_id"));
    };

    private final JdbcClient jdbc;

    SubscriptionPersistenceAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Subscription> findLive(UUID userId) {
        return jdbc.sql("""
                        SELECT id, user_id, plan_code, status, billing_interval, trial_ends_at, current_period_start,
                               current_period_end, cancel_at_period_end, provider, provider_subscription_id
                          FROM subscriptions WHERE user_id = :userId AND\s""" + LIVE)
                .param("userId", userId).query(MAPPER).optional();
    }

    @Override
    public boolean hadTrial(UUID userId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM subscriptions WHERE user_id = :userId AND trial_ends_at IS NOT NULL)")
                .param("userId", userId).query(Boolean.class).single();
    }

    @Override
    public boolean insertIfNoLiveOne(Subscription s) {
        // El índice único parcial (uno vigente por usuario) hace de árbitro: el que llega tarde no inserta nada.
        int rows = jdbc.sql("""
                        INSERT INTO subscriptions (id, user_id, plan_code, status, billing_interval, trial_ends_at,
                                                   current_period_start, current_period_end, cancel_at_period_end,
                                                   provider, provider_subscription_id)
                        VALUES (:id, :userId, :plan, :status, :interval, CAST(:trialEnds AS timestamptz),
                                :start, :end, :cancel, CAST(:provider AS varchar), CAST(:providerId AS varchar))
                        ON CONFLICT (user_id) WHERE status IN ('TRIALING', 'ACTIVE', 'PAST_DUE') DO NOTHING""")
                .param("id", s.id()).param("userId", s.userId()).param("plan", s.planCode())
                .param("status", s.status().name()).param("interval", s.interval().name())
                .param("trialEnds", s.trialEndsAt() == null ? null : utc(s.trialEndsAt()))
                .param("start", utc(s.currentPeriodStart())).param("end", utc(s.currentPeriodEnd()))
                .param("cancel", s.cancelAtPeriodEnd())
                .param("provider", s.provider() == null ? null : s.provider().name())
                .param("providerId", s.providerSubscriptionId())
                .update();
        return rows == 1;
    }

    @Override
    public boolean cancelAtPeriodEnd(UUID userId, Instant now) {
        return jdbc.sql("UPDATE subscriptions SET cancel_at_period_end = true WHERE user_id = :userId AND "
                        + LIVE + " AND current_period_end > :now")
                .param("userId", userId).param("now", utc(now)).update() == 1;
    }

    @Override
    public int expireDue(Instant now) {
        return jdbc.sql("UPDATE subscriptions SET status = 'EXPIRED' WHERE " + LIVE
                        + " AND current_period_end <= :now AND (cancel_at_period_end OR status = 'TRIALING')")
                .param("now", utc(now)).update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
