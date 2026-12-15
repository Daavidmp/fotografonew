package com.photographynow.corrections.infrastructure.adapter.out.plans;

import com.photographynow.corrections.application.port.out.CorrectionQuotaPort;
import com.photographynow.plans.application.port.in.PremiumAccessUseCase;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Cupo de correcciones: el límite lo da el contexto de planes (solo por su puerto público) y el gasto se cuenta aquí,
 * con las propias tablas de correcciones. Un cerrojo consultivo por persona serializa las peticiones simultáneas.
 */
@Component("correctionsPlansAdapter")
class CorrectionPlansAdapter implements CorrectionQuotaPort {

    private final PremiumAccessUseCase plans;
    private final JdbcClient jdbc;

    CorrectionPlansAdapter(PremiumAccessUseCase plans, JdbcClient jdbc) {
        this.plans = plans;
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Integer> monthlyQuota(UUID studentId) {
        return plans.monthlyCorrectionQuota(studentId);
    }

    @Override
    public int usedSinceLocking(UUID studentId, Instant since) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))").param("key", "corrections-quota:" + studentId).query().singleRow();
        return jdbc.sql("SELECT count(*) FROM corrections WHERE student_id = :student AND status <> 'CANCELLED' AND requested_at >= :since")
                .param("student", studentId).param("since", Timestamp.from(since))
                .query(Integer.class).single();
    }
}
