package com.photographynow.identity.application.service;

import com.photographynow.identity.application.AccessToken;
import com.photographynow.identity.application.port.out.TokenIssuer;
import com.photographynow.identity.domain.User;
import java.time.Instant;

class FakeTokenIssuer implements TokenIssuer {

    static final Instant EXPIRES_AT = Instant.parse("2026-12-15T10:30:00Z");

    @Override
    public AccessToken issueFor(User user) {
        return new AccessToken("token-de-" + user.id(), EXPIRES_AT);
    }
}
