package com.photographynow.plans.infrastructure.adapter.out.persistence;

import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.domain.Plan;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class PlanPersistenceAdapter implements LoadPlanPort {

    private static final String SELECT = """
            SELECT code, name, monthly_price_cents, yearly_price_cents, currency, monthly_correction_quota,
                   ad_free, all_lessons, trial_days, active
              FROM plans""";

    private static final RowMapper<Plan> MAPPER = (rs, i) -> new Plan(rs.getString("code"), rs.getString("name"),
            rs.getObject("monthly_price_cents", Integer.class), rs.getObject("yearly_price_cents", Integer.class),
            rs.getString("currency"), rs.getObject("monthly_correction_quota", Integer.class),
            rs.getBoolean("ad_free"), rs.getBoolean("all_lessons"), rs.getInt("trial_days"), rs.getBoolean("active"));

    private final JdbcClient jdbc;

    PlanPersistenceAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Plan> findActive() {
        return jdbc.sql(SELECT + " WHERE active ORDER BY (code = 'FREE') DESC, code").query(MAPPER).list();
    }

    @Override
    public Optional<Plan> findByCode(String code) {
        return jdbc.sql(SELECT + " WHERE code = :code").param("code", code).query(MAPPER).optional();
    }
}
