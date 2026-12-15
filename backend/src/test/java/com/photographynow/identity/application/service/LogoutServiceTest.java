package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.in.AuthenticateUserUseCase.Command;
import com.photographynow.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogoutServiceTest {

    private final SessionTestKit kit = new SessionTestKit();
    private User ana;
    private Session phone;
    private Session laptop;

    @BeforeEach
    void anaIsLoggedInOnTwoDevices() {
        ana = kit.registerAna();
        phone = kit.authenticate.authenticate(new Command("ana@mail.com", "clave-segura-1", "iPhone"));
        laptop = kit.authenticate.authenticate(new Command("ana@mail.com", "clave-segura-1", "Portátil"));
    }

    @Test
    void closes_only_the_session_of_that_device() {
        kit.logout.logout(phone.refreshToken());

        assertThat(kit.refreshTokens.findByHash("hash(" + phone.refreshToken() + ")").orElseThrow().isRevoked()).isTrue();
        assertThat(kit.refreshTokens.findByHash("hash(" + laptop.refreshToken() + ")").orElseThrow().isRevoked()).isFalse();
        assertThat(kit.refreshTokens.activeCountOf(ana.id())).isEqualTo(1);
    }

    @Test
    void closing_a_session_twice_is_not_an_error() {
        kit.logout.logout(phone.refreshToken());

        assertThatCode(() -> kit.logout.logout(phone.refreshToken())).doesNotThrowAnyException();
    }

    @Test
    void closing_an_unknown_or_missing_token_is_not_an_error() {
        assertThatCode(() -> kit.logout.logout("token-inventado")).doesNotThrowAnyException();
        assertThatCode(() -> kit.logout.logout(null)).doesNotThrowAnyException();
        assertThatCode(() -> kit.logout.logout("  ")).doesNotThrowAnyException();
    }
}
