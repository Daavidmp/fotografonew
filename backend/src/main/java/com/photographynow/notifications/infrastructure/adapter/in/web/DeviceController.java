package com.photographynow.notifications.infrastructure.adapter.in.web;

import com.photographynow.notifications.application.port.in.ManageDevicesUseCase;
import com.photographynow.notifications.domain.DevicePlatform;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Tokens de dispositivo para push de quien hace la petición. */
@RestController
@RequestMapping("/api/devices")
class DeviceController {

    private final ManageDevicesUseCase devices;

    DeviceController(ManageDevicesUseCase devices) {
        this.devices = devices;
    }

    /** Registra (o reasigna a quien lo registra) el token del dispositivo. Idempotente. */
    @PutMapping
    void register(@RequestBody RegisterRequest body, @AuthenticationPrincipal Jwt token) {
        devices.register(userId(token), body.platform(), body.token());
    }

    /** Se llama al cerrar sesión. Solo borra un token mío; si no existe, no pasa nada. */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unregister(@RequestBody UnregisterRequest body, @AuthenticationPrincipal Jwt token) {
        devices.unregister(userId(token), body.token());
    }

    record RegisterRequest(DevicePlatform platform, String token) {
    }

    record UnregisterRequest(String token) {
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
