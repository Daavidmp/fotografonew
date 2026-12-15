package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.RefreshToken;
import java.util.Optional;

public interface LoadRefreshTokenPort {

    Optional<RefreshToken> findByHash(String tokenHash);
}
