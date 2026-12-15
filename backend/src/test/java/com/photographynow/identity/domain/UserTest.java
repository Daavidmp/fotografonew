package com.photographynow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final Email EMAIL = new Email("ana@mail.com");

    @Test
    void a_new_account_is_an_active_student_who_has_never_logged_in() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);

        assertThat(user.roles()).containsExactly(Role.STUDENT);
        assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.experienceLevel()).isEqualTo(ExperienceLevel.BEGINNER);
        assertThat(user.createdAt()).isEqualTo(NOW);
        assertThat(user.lastLoginAt()).isNull();
        assertThat(user.canLogin()).isTrue();
    }

    @Test
    void keeps_the_experience_level_chosen_when_registering() {
        assertThat(User.register(EMAIL, "hash", "Ana", ExperienceLevel.ADVANCED, NOW).experienceLevel())
                .isEqualTo(ExperienceLevel.ADVANCED);
    }

    @Test
    void trims_the_display_name() {
        assertThat(User.register(EMAIL, "hash", "  Ana  ", null, NOW).displayName()).isEqualTo("Ana");
    }

    @Test
    void rejects_blank_or_too_long_display_names() {
        assertThatThrownBy(() -> User.register(EMAIL, "hash", "   ", null, NOW)).isInstanceOf(InvalidUserDataException.class);
        assertThatThrownBy(() -> User.register(EMAIL, "hash", null, null, NOW)).isInstanceOf(InvalidUserDataException.class);
        assertThatThrownBy(() -> User.register(EMAIL, "hash", "x".repeat(81), null, NOW)).isInstanceOf(InvalidUserDataException.class);
    }

    @Test
    void only_active_accounts_with_a_password_can_log_in() {
        UserId id = UserId.generate();
        User suspended = User.restore(id, EMAIL, "hash", "Ana", ExperienceLevel.BEGINNER,
                EnumSet.of(Role.STUDENT), UserStatus.SUSPENDED, NOW, null);
        User socialOnly = User.restore(id, EMAIL, null, "Ana", ExperienceLevel.BEGINNER,
                EnumSet.of(Role.STUDENT), UserStatus.ACTIVE, NOW, null);

        assertThat(suspended.canLogin()).isFalse();
        assertThat(socialOnly.canLogin()).isFalse();
    }

    @Test
    void records_the_last_login() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);
        Instant later = NOW.plusSeconds(60);

        user.recordLogin(later);

        assertThat(user.lastLoginAt()).isEqualTo(later);
    }

    @Test
    void a_role_can_be_granted_and_the_student_role_is_kept() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);

        user.grantRole(Role.ADMIN);

        assertThat(user.roles()).containsExactlyInAnyOrder(Role.STUDENT, Role.ADMIN);
    }

    @Test
    void granting_the_same_role_twice_changes_nothing() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);

        user.grantRole(Role.CORRECTOR);
        user.grantRole(Role.CORRECTOR);

        assertThat(user.roles()).containsExactlyInAnyOrder(Role.STUDENT, Role.CORRECTOR);
    }

    @Test
    void roles_stay_unmodifiable_after_granting_one() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);
        user.grantRole(Role.INSTRUCTOR);

        assertThatThrownBy(() -> user.roles().add(Role.ADMIN)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void roles_cannot_be_changed_from_outside() {
        User user = User.register(EMAIL, "hash", "Ana", null, NOW);

        assertThatThrownBy(() -> user.roles().add(Role.ADMIN)).isInstanceOf(UnsupportedOperationException.class);
    }
}
