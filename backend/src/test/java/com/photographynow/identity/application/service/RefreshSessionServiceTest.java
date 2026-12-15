package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.in.AuthenticateUserUseCase;
import com.photographynow.identity.application.port.in.RefreshSessionUseCase.Command;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.InvalidRefreshTokenException;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserStatus;
import java.time.Duration;
import java.util.EnumSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RefreshSessionServiceTest {

    private final SessionTestKit kit = new SessionTestKit();
    private User ana;
    private Session firstSession;

    @BeforeEach
    void anaHasLoggedIn() {
        ana = kit.registerAna();
        firstSession = kit.authenticate.authenticate(new AuthenticateUserUseCase.Command("ana@mail.com", "clave-segura-1", "iPhone"));
    }

    private Session refresh(String token) {
        return kit.refresh.refresh(new Command(token, "iPhone"));
    }

    @Test
    void gives_a_new_access_token_and_a_new_refresh_token() {
        Session renewed = refresh(firstSession.refreshToken());

        assertThat(renewed.accessToken().value()).isEqualTo("token-de-" + ana.id());
        assertThat(renewed.refreshToken()).isNotEqualTo(firstSession.refreshToken());
    }

    @Test
    void the_token_that_was_used_is_revoked_and_the_new_one_is_active() {
        refresh(firstSession.refreshToken());

        assertThat(kit.refreshTokens.findByHash("hash(" + firstSession.refreshToken() + ")").orElseThrow().isRevoked()).isTrue();
        assertThat(kit.refreshTokens.activeCountOf(ana.id())).isEqualTo(1);
    }

    @Test
    void the_chain_can_go_on_renewing() {
        Session second = refresh(firstSession.refreshToken());
        Session third = refresh(second.refreshToken());

        assertThat(third.refreshToken()).isNotIn(firstSession.refreshToken(), second.refreshToken());
    }

    @Test
    void each_renewal_starts_a_fresh_lifetime() {
        kit.clock.advance(Duration.ofDays(10));

        Session renewed = refresh(firstSession.refreshToken());

        assertThat(renewed.refreshTokenExpiresAt()).isEqualTo(SessionTestKit.START.plus(Duration.ofDays(10)).plus(SessionTestKit.REFRESH_LIFETIME));
    }

    @Test
    void a_token_cannot_be_used_twice_and_reusing_it_closes_every_session_of_that_person() {
        Session otherDevice = kit.authenticate.authenticate(new AuthenticateUserUseCase.Command("ana@mail.com", "clave-segura-1", "Portátil"));
        Session renewed = refresh(firstSession.refreshToken());           // uso legítimo

        // Alguien presenta de nuevo el token ya usado: se asume robo.
        assertThatThrownBy(() -> refresh(firstSession.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);

        // Ni el token nuevo, ni el del otro dispositivo sirven ya.
        assertThat(kit.refreshTokens.activeCountOf(ana.id())).isZero();
        assertThatThrownBy(() -> refresh(renewed.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);
        assertThatThrownBy(() -> refresh(otherDevice.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void rejects_an_expired_token() {
        kit.clock.advance(SessionTestKit.REFRESH_LIFETIME.plusSeconds(1));

        assertThatThrownBy(() -> refresh(firstSession.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void still_accepts_a_token_one_second_before_it_expires() {
        kit.clock.advance(SessionTestKit.REFRESH_LIFETIME.minusSeconds(1));

        assertThat(refresh(firstSession.refreshToken())).isNotNull();
    }

    @Test
    void rejects_unknown_blank_and_missing_tokens() {
        assertThatThrownBy(() -> refresh("token-inventado")).isInstanceOf(InvalidRefreshTokenException.class);
        assertThatThrownBy(() -> refresh("   ")).isInstanceOf(InvalidRefreshTokenException.class);
        assertThatThrownBy(() -> refresh(null)).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void rejects_the_renewal_when_the_account_has_been_suspended_and_closes_its_sessions() {
        kit.users.save(User.restore(new UserId(ana.id().value()), ana.email(), ana.passwordHash(), "Ana", ExperienceLevel.BEGINNER,
                EnumSet.of(Role.STUDENT), UserStatus.SUSPENDED, ana.createdAt(), null));

        assertThatThrownBy(() -> refresh(firstSession.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);
        assertThat(kit.refreshTokens.activeCountOf(ana.id())).isZero();
    }

    @Test
    void a_token_revoked_by_logout_cannot_be_renewed() {
        kit.logout.logout(firstSession.refreshToken());

        assertThatThrownBy(() -> refresh(firstSession.refreshToken())).isInstanceOf(InvalidRefreshTokenException.class);
    }
}
