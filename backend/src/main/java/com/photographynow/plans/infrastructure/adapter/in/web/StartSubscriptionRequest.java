package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.domain.BillingInterval;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record StartSubscriptionRequest(@NotBlank String planCode, @NotNull BillingInterval interval) {
}
