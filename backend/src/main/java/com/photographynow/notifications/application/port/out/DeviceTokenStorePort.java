package com.photographynow.notifications.application.port.out;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.domain.DeviceRegistration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Almacén de tokens de dispositivo. */
public interface DeviceTokenStorePort {

    /**
     * Alta atómica: si el token existe (de quien sea) pasa a {@code registration.userId()}. Después descarta los más
     * antiguos de ese usuario hasta dejar como mucho {@code maxPerUser}; el recién registrado nunca se descarta.
     */
    void register(DeviceRegistration registration, Instant now, int maxPerUser);

    /** Borra el token solo si es de {@code userId}. */
    void remove(UUID userId, String token);

    List<DeviceTokenView> findByUser(UUID userId);
}
