package com.photographynow.payments.infrastructure.adapter.in.web;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.application.Paging;
import com.photographynow.payments.application.port.in.ListMyPaymentsUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Solo lectura. A propósito no hay endpoint que confirme, falle o reembolse pagos: cualquiera se daría por pagado. Eso
 * lo harán el webhook del proveedor (con verificación de firma) y los casos de uso públicos del contexto.
 */
@RestController
@RequestMapping("/api/payments")
class PaymentController {

    private final ListMyPaymentsUseCase listMine;

    PaymentController(ListMyPaymentsUseCase listMine) {
        this.listMine = listMine;
    }

    @GetMapping("/mine")
    List<PaymentView> mine(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                           @AuthenticationPrincipal Jwt token) {
        return listMine.list(UUID.fromString(token.getSubject()), Paging.of(page, size));
    }
}
