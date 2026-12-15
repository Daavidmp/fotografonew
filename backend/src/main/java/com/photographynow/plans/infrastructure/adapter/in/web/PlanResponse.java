package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.domain.Plan;

/** Un plan del catálogo. Un precio {@code null} significa "por definir"; una cuota {@code null}, "sin límite". */
record PlanResponse(String code, String name, Integer monthlyPriceCents, Integer yearlyPriceCents, String currency,
                    Integer monthlyCorrectionQuota, boolean adFree, boolean allLessons, int trialDays) {

    static PlanResponse from(Plan p) {
        return new PlanResponse(p.code(), p.name(), p.monthlyPriceCents(), p.yearlyPriceCents(), p.currency(),
                p.monthlyCorrectionQuota(), p.adFree(), p.allLessons(), p.trialDays());
    }
}
