package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.Role;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;
import com.photographynow.identity.domain.UserStatus;
import java.time.Instant;
import java.util.EnumSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserDirectoryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final InMemoryUsers users = new InMemoryUsers();
    private final UserDirectoryService service = new UserDirectoryService(users);

    private User user(String email, Role... extraRoles) {
        User user = User.register(new Email(email), "hash", "Persona " + email, null, NOW);
        for (Role role : extraRoles) {
            user.grantRole(role);
        }
        return users.save(user);
    }

    @Test
    void several_people_at_once_skipping_the_unknown_ones() {
        User ana = user("ana@mail.com");
        User angel = user("angel@mail.com", Role.CORRECTOR);

        var found = service.findAll(java.util.List.of(ana.id().value(), UUID.randomUUID(), angel.id().value()));

        assertThat(found).extracting(e -> e.id()).containsExactly(ana.id().value(), angel.id().value());
        assertThat(found).extracting(e -> e.staff()).containsExactly(false, true);
        assertThat(service.findAll(java.util.List.of())).isEmpty();
    }

    @Test
    void a_student_is_not_staff() {
        User ana = user("ana@mail.com");

        assertThat(service.find(ana.id().value())).hasValueSatisfying(entry -> {
            assertThat(entry.id()).isEqualTo(ana.id().value());
            assertThat(entry.displayName()).isEqualTo("Persona ana@mail.com");
            assertThat(entry.staff()).isFalse();
            assertThat(entry.active()).isTrue();
        });
    }

    @Test
    void correctors_instructors_and_admins_are_staff() {
        assertThat(service.find(user("c@mail.com", Role.CORRECTOR).id().value()).orElseThrow().staff()).isTrue();
        assertThat(service.find(user("i@mail.com", Role.INSTRUCTOR).id().value()).orElseThrow().staff()).isTrue();
        assertThat(service.find(user("a@mail.com", Role.ADMIN).id().value()).orElseThrow().staff()).isTrue();
    }

    @Test
    void suspended_and_deleted_accounts_are_not_active() {
        User ana = user("ana@mail.com");
        for (UserStatus status : new UserStatus[] {UserStatus.SUSPENDED, UserStatus.DELETED}) {
            users.save(User.restore(new UserId(ana.id().value()), ana.email(), ana.passwordHash(), "Ana", ExperienceLevel.BEGINNER,
                    EnumSet.of(Role.STUDENT), status, ana.createdAt(), null));

            assertThat(service.find(ana.id().value()).orElseThrow().active()).isFalse();
        }
    }

    @Test
    void an_unknown_person_is_empty_not_an_error() {
        assertThat(service.find(UUID.randomUUID())).isEmpty();
    }
}
