package com.photographynow.plans.application.port.in;

import com.photographynow.plans.domain.Plan;
import java.util.List;

public interface ListPlansUseCase {

    /** Los planes activos del catálogo. */
    List<Plan> list();
}
