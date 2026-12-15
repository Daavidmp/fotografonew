package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.application.port.in.RegisterUserUseCase.Command;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.InvalidUserDataException;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RegisterUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final InMemoryUsers users = new InMemoryUsers();
    private final RegisterUserService service = new RegisterUserService(
            users, users, new FakePasswordHasher(), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void creates_an_active_student_and_stores_it() {
        User user = service.register(new Command("Ana@Mail.com", "clave-segura-1", "Ana", ExperienceLevel.PRACTICING));

        assertThat(user.email()).isEqualTo(new Email("ana@mail.com"));
        assertThat(user.roles()).containsExactly(Role.STUDENT);
        assertThat(user.experienceLevel()).isEqualTo(ExperienceLevel.PRACTICING);
        assertThat(user.createdAt()).isEqualTo(NOW);
        assertThat(users.findById(user.id())).contains(user);
    }

    @Test
    void stores_the_password_hashed_never_in_plain_text() {
        User user = service.register(new Command("ana@mail.com", "clave-segura-1", "Ana", null));

        assertThat(user.passwordHash()).isNotEqualTo("clave-segura-1");
        assertThat(user.passwordHash()).isEqualTo("hashed:clave-segura-1");
    }

    @Test
    void rejects_an_email_that_is_already_registered_whatever_its_capitalization() {
        service.register(new Command("ana@mail.com", "clave-segura-1", "Ana", null));

        assertThatThrownBy(() -> service.register(new Command("ANA@MAIL.COM", "otra-clave-22", "Otra Ana", null)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(users.size()).isEqualTo(1);
    }

    @Test
    void rejects_a_short_password_without_creating_the_account() {
        assertThatThrownBy(() -> service.register(new Command("ana@mail.com", "corta", "Ana", null)))
                .isInstanceOf(InvalidUserDataException.class);
        assertThat(users.size()).isZero();
    }

    @Test
    void rejects_an_invalid_email() {
        assertThatThrownBy(() -> service.register(new Command("no-es-un-correo", "clave-segura-1", "Ana", null)))
                .isInstanceOf(InvalidUserDataException.class);
        assertThat(users.size()).isZero();
    }
}
