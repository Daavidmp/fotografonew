package com.photographynow.notifications.application;

import com.photographynow.notifications.domain.DevicePlatform;
import java.util.UUID;

/** Un dispositivo registrado de un usuario, al que se le puede enviar un push. */
public record DeviceTokenView(UUID id, UUID userId, DevicePlatform platform, String token) {
}
