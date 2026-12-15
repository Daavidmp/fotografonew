package com.photographynow.notifications.application.service;

import com.photographynow.notifications.application.port.in.ManageDevicesUseCase;
import com.photographynow.notifications.application.port.out.DeviceTokenStorePort;
import com.photographynow.notifications.domain.DevicePlatform;
import com.photographynow.notifications.domain.DeviceRegistration;
import com.photographynow.notifications.domain.InvalidDeviceException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageDevicesService implements ManageDevicesUseCase {

    private final DeviceTokenStorePort devices;
    private final Clock clock;

    ManageDevicesService(DeviceTokenStorePort devices, Clock clock) {
        this.devices = devices;
        this.clock = clock;
    }

    @Override
    public void register(UUID userId, DevicePlatform platform, String token) {
        devices.register(new DeviceRegistration(userId, platform, token), clock.instant(), DeviceRegistration.MAX_TOKENS_PER_USER);
    }

    @Override
    public void unregister(UUID userId, String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidDeviceException("El token no puede estar vacío");
        }
        devices.remove(userId, token.strip());
    }
}
