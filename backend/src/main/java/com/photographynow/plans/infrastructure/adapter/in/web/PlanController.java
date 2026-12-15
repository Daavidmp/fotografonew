package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.application.port.in.ListPlansUseCase;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans")
class PlanController {

    private final ListPlansUseCase listPlans;

    PlanController(ListPlansUseCase listPlans) {
        this.listPlans = listPlans;
    }

    @GetMapping
    List<PlanResponse> list() {
        return listPlans.list().stream().map(PlanResponse::from).toList();
    }
}
