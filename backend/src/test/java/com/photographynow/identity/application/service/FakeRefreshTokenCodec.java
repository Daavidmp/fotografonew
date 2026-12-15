package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.out.RefreshTokenCodec;

/** Tokens predecibles ("refresh-1", "refresh-2"...) para poder afirmar sobre ellos en los tests. */
class FakeRefreshTokenCodec implements RefreshTokenCodec {

    private int counter = 0;

    @Override
    public String generate() {
        return "refresh-" + (++counter);
    }

    @Override
    public String hash(String token) {
        return "hash(" + token + ")";
    }
}
