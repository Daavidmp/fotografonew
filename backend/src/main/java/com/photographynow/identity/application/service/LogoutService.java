package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.in.LogoutUseCase;
import com.photographynow.identity.application.port.out.RefreshTokenCodec;
import com.photographynow.identity.application.port.out.RevokeRefreshTokenPort;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class LogoutService implements LogoutUseCase {

    private final RevokeRefreshTokenPort revokeRefreshToken;
    private final RefreshTokenCodec codec;
    private final Clock clock;

    LogoutService(RevokeRefreshTokenPort revokeRefreshToken, RefreshTokenCodec codec, Clock clock) {
        this.revokeRefreshToken = revokeRefreshToken;
        this.codec = codec;
        this.clock = clock;
    }

    @Override
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        revokeRefreshToken.revokeIfActive(codec.hash(refreshToken), clock.instant());
    }
}
