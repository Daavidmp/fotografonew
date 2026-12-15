package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.RefreshToken;

public interface SaveRefreshTokenPort {

    RefreshToken save(RefreshToken token);
}
