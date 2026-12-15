package com.photographynow.plans.application.service;

import com.photographynow.plans.application.port.in.ListPlansUseCase;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.domain.Plan;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListPlansService implements ListPlansUseCase {

    private final LoadPlanPort loadPlan;

    ListPlansService(LoadPlanPort loadPlan) {
        this.loadPlan = loadPlan;
    }

    @Override
    public List<Plan> list() {
        return loadPlan.findActive();
    }
}
