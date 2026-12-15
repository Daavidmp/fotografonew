package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.domain.AlreadySubscribedException;
import com.photographynow.plans.domain.FreePlanNotPurchasableException;
import com.photographynow.plans.domain.NoLiveSubscriptionException;
import com.photographynow.plans.domain.PaymentNotAvailableException;
import com.photographynow.plans.domain.PlanNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de planes a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.plans")
class PlansExceptionHandler {

    @ExceptionHandler(PlanNotFoundException.class)
    ProblemDetail planNotFound(PlanNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Plan no encontrado", e.getMessage());
    }

    @ExceptionHandler(NoLiveSubscriptionException.class)
    ProblemDetail noSubscription(NoLiveSubscriptionException e) {
        return problem(HttpStatus.NOT_FOUND, "Sin suscripción vigente", e.getMessage());
    }

    @ExceptionHandler(FreePlanNotPurchasableException.class)
    ProblemDetail free(FreePlanNotPurchasableException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(AlreadySubscribedException.class)
    ProblemDetail alreadySubscribed(AlreadySubscribedException e) {
        return problem(HttpStatus.CONFLICT, "Ya suscrita", e.getMessage());
    }

    @ExceptionHandler(PaymentNotAvailableException.class)
    ProblemDetail paymentNotAvailable(PaymentNotAvailableException e) {
        return problem(HttpStatus.PAYMENT_REQUIRED, "Pago no disponible", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
