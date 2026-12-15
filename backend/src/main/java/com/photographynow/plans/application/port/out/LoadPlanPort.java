package com.photographynow.plans.application.port.out;

import com.photographynow.plans.domain.Plan;
import java.util.List;
import java.util.Optional;

public interface LoadPlanPort {

    List<Plan> findActive();

    /** Cualquier plan, activo o no. */
    Optional<Plan> findByCode(String code);
}
