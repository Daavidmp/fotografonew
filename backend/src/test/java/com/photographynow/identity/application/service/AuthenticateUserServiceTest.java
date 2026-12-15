package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.in.AuthenticateUserUseCase.Command;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.InvalidCredentialsException;
import com.photographynow.identity.domain.RefreshToken;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserStatus;
import java.util.EnumSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthenticateUserServiceTest {

    private final SessionTestKit kit = new SessionTestKit();
    private User ana;

    @BeforeEach
    void anaIsRegistered() {
        ana = kit.registerAna();
    }

    private Command login(String email, String password) {
        return new Command(email, password, "iPhone de Ana");
    }

    @Test
    void opens_a_session_with_an_access_token_and_a_refresh_token_when_credentials_are_correct() {
        Session session = kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1"));

        assertThat(session.accessToken().value()).isEqualTo("token-de-" + ana.id());
        assertThat(session.refreshToken()).isEqualTo("refresh-1");
        assertThat(session.refreshTokenExpiresAt()).isEqualTo(SessionTestKit.START.plus(SessionTestKit.REFRESH_LIFETIME));
    }

    @Test
    void stores_only_the_hash_of_the_refresh_token_together_with_the_device() {
        Session session = kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1"));

        RefreshToken stored = kit.refreshTokens.all().getFirst();
        assertThat(stored.tokenHash()).isEqualTo("hash(refresh-1)").isNotEqualTo(session.refreshToken());
        assertThat(stored.userId()).isEqualTo(ana.id());
        assertThat(stored.userAgent()).isEqualTo("iPhone de Ana");
        assertThat(stored.isRevoked()).isFalse();
    }

    @Test
    void every_login_opens_its_own_independent_session() {
        Session phone = kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1"));
        Session laptop = kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1"));

        assertThat(phone.refreshToken()).isNotEqualTo(laptop.refreshToken());
        assertThat(kit.refreshTokens.activeCountOf(ana.id())).isEqualTo(2);
    }

    @Test
    void accepts_the_email_in_any_capitalization() {
        assertThat(kit.authenticate.authenticate(login("  ANA@Mail.com ", "clave-segura-1")).accessToken().value())
                .startsWith("token-de-");
    }

    @Test
    void records_the_moment_of_the_login() {
        kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1"));

        assertThat(kit.users.findById(ana.id()).orElseThrow().lastLoginAt()).isEqualTo(SessionTestKit.START);
    }

    @Test
    void rejects_a_wrong_password_without_opening_a_session() {
        assertThatThrownBy(() -> kit.authenticate.authenticate(login("ana@mail.com", "clave-equivocada")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(kit.users.findById(ana.id()).orElseThrow().lastLoginAt()).isNull();
        assertThat(kit.refreshTokens.all()).isEmpty();
    }

    @Test
    void gives_the_same_error_for_an_unknown_email_so_accounts_cannot_be_discovered() {
        assertThatThrownBy(() -> kit.authenticate.authenticate(login("nadie@mail.com", "clave-segura-1")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage(new InvalidCredentialsException().getMessage());
    }

    @Test
    void treats_a_malformed_email_as_an_unknown_account() {
        assertThatThrownBy(() -> kit.authenticate.authenticate(login("esto no es un correo", "clave-segura-1")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void still_compares_a_password_when_the_email_does_not_exist_to_take_the_same_time() {
        int checksBefore = kit.hasher.matchChecks;

        assertThatThrownBy(() -> kit.authenticate.authenticate(login("nadie@mail.com", "clave-segura-1")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(kit.hasher.matchChecks).isEqualTo(checksBefore + 1);
    }

    @Test
    void rejects_a_suspended_account_even_with_the_right_password() {
        kit.users.save(User.restore(new UserId(ana.id().value()), ana.email(), ana.passwordHash(), "Ana", ExperienceLevel.BEGINNER,
                EnumSet.of(Role.STUDENT), UserStatus.SUSPENDED, ana.createdAt(), null));

        assertThatThrownBy(() -> kit.authenticate.authenticate(login("ana@mail.com", "clave-segura-1")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(kit.refreshTokens.all()).isEmpty();
    }

    @Test
    void rejects_a_missing_password() {
        assertThatThrownBy(() -> kit.authenticate.authenticate(login("ana@mail.com", null)))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
