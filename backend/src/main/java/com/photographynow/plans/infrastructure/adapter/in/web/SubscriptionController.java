package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.application.port.in.CancelSubscriptionUseCase;
import com.photographynow.plans.application.port.in.GetMySubscriptionUseCase;
import com.photographynow.plans.application.port.in.StartSubscriptionUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/subscriptions")
class SubscriptionController {

    private final GetMySubscriptionUseCase getMine;
    private final StartSubscriptionUseCase start;
    private final CancelSubscriptionUseCase cancel;

    SubscriptionController(GetMySubscriptionUseCase getMine, StartSubscriptionUseCase start, CancelSubscriptionUseCase cancel) {
        this.getMine = getMine;
        this.start = start;
        this.cancel = cancel;
    }

    /** Mi suscripción vigente o, si no tengo, el plan gratuito. */
    @GetMapping("/me")
    SubscriptionResponse me(@AuthenticationPrincipal Jwt token) {
        return SubscriptionResponse.from(getMine.get(userId(token)));
    }

    @PostMapping
    ResponseEntity<SubscriptionResponse> start(@Valid @RequestBody StartSubscriptionRequest body, @AuthenticationPrincipal Jwt token) {
        var subscription = start.start(userId(token), body.planCode(), body.interval());
        return ResponseEntity.status(HttpStatus.CREATED).body(SubscriptionResponse.from(subscription));
    }

    /** Que no se renueve; sigue vigente hasta el final del periodo. Repetirlo es inocuo. */
    @PostMapping("/me/cancel")
    SubscriptionResponse cancel(@AuthenticationPrincipal Jwt token) {
        return SubscriptionResponse.from(cancel.cancel(userId(token)));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
