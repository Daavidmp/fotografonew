package com.photographynow.identity.application.port.out;

import java.time.Duration;

/** Reglas de duración de las sesiones, que viven en la configuración y no en el código. */
public interface SessionPolicy {

    Duration refreshTokenLifetime();
}
