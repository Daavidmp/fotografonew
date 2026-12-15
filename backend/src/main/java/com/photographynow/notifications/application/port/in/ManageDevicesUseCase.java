package com.photographynow.notifications.application.port.in;

import com.photographynow.notifications.domain.DevicePlatform;
import java.util.UUID;

/** Dispositivos de un usuario que pueden recibir push. */
public interface ManageDevicesUseCase {

    /**
     * Registra el token. Es único global: si lo tenía otra persona pasa a quien lo registra (el dispositivo cambió
     * de manos). Idempotente para el mismo usuario.
     *
     * @throws com.photographynow.notifications.domain.InvalidDeviceException si el token o la plataforma no valen
     */
    void register(UUID userId, DevicePlatform platform, String token);

    /** Borra el token solo si es de {@code userId}; si no existe o es de otro, no hace nada. */
    void unregister(UUID userId, String token);
}
