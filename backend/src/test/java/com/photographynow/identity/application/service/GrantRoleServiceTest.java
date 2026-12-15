package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.application.port.in.GrantRoleUseCase.Command;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.InvalidUserDataException;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserNotFoundException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class GrantRoleServiceTest {

    private final InMemoryUsers users = new InMemoryUsers();
    private final GrantRoleService service = new GrantRoleService(users, users);

    private User ana() {
        return users.save(User.register(new Email("ana@mail.com"), "hash", "Ana", null, Instant.parse("2026-12-15T10:00:00Z")));
    }

    @Test
    void grants_the_role_and_keeps_the_previous_ones() {
        User ana = ana();

        service.grant(new Command("ana@mail.com", Role.ADMIN));

        assertThat(users.findById(ana.id()).orElseThrow().roles()).containsExactlyInAnyOrder(Role.STUDENT, Role.ADMIN);
    }

    @Test
    void finds_the_account_whatever_the_capitalization() {
        User ana = ana();

        service.grant(new Command(" ANA@Mail.COM ", Role.CORRECTOR));

        assertThat(users.findById(ana.id()).orElseThrow().roles()).contains(Role.CORRECTOR);
    }

    @Test
    void granting_twice_is_harmless() {
        User ana = ana();

        service.grant(new Command("ana@mail.com", Role.ADMIN));
        service.grant(new Command("ana@mail.com", Role.ADMIN));

        assertThat(users.findById(ana.id()).orElseThrow().roles()).containsExactlyInAnyOrder(Role.STUDENT, Role.ADMIN);
    }

    @Test
    void fails_when_there_is_no_such_account() {
        assertThatThrownBy(() -> service.grant(new Command("nadie@mail.com", Role.ADMIN)))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void fails_on_a_malformed_email() {
        assertThatThrownBy(() -> service.grant(new Command("esto no es un correo", Role.ADMIN)))
                .isInstanceOf(InvalidUserDataException.class);
    }
}
