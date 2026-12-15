package com.photographynow.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.identity.application.port.in.ManageAccountUseCase.UpdateCommand;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.InvalidUserDataException;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.WrongPasswordException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ManageAccountServiceTest {

    private final SessionTestKit kit = new SessionTestKit();
    private final ManageAccountService account = new ManageAccountService(kit.users, kit.users, kit.hasher);
    private User ana;

    @BeforeEach
    void anaIsRegistered() {
        ana = kit.registerAna();
    }

    private User reload() {
        return kit.users.findById(ana.id()).orElseThrow();
    }

    @Test
    void accepts_the_right_password() {
        account.verifyPassword(ana.id(), "clave-segura-1");
    }

    @Test
    void rejects_a_wrong_password_when_verifying() {
        assertThatThrownBy(() -> account.verifyPassword(ana.id(), "otra-clave-9"))
                .isInstanceOf(WrongPasswordException.class);
    }

    @Test
    void changes_name_email_level_and_password_together() {
        account.update(ana.id(), new UpdateCommand("clave-segura-1", "  Ana Gil ", "ANA.GIL@mail.com",
                ExperienceLevel.ADVANCED, "clave-nueva-22"));

        User saved = reload();
        assertThat(saved.displayName()).isEqualTo("Ana Gil");
        assertThat(saved.email()).isEqualTo(new Email("ana.gil@mail.com"));
        assertThat(saved.experienceLevel()).isEqualTo(ExperienceLevel.ADVANCED);
        assertThat(saved.passwordHash()).isEqualTo("hashed:clave-nueva-22");
    }

    @Test
    void leaves_untouched_what_is_not_sent() {
        account.update(ana.id(), new UpdateCommand("clave-segura-1", "Ana Gil", null, null, null));

        User saved = reload();
        assertThat(saved.email()).isEqualTo(new Email("ana@mail.com"));
        assertThat(saved.passwordHash()).isEqualTo("hashed:clave-segura-1");
    }

    @Test
    void changes_nothing_when_the_current_password_is_wrong() {
        assertThatThrownBy(() -> account.update(ana.id(), new UpdateCommand("otra-clave-9", "Pirata", null, null, null)))
                .isInstanceOf(WrongPasswordException.class);

        assertThat(reload().displayName()).isEqualTo("Ana");
    }

    @Test
    void refuses_an_email_that_belongs_to_another_account() {
        kit.users.save(User.register(new Email("bea@mail.com"), "hashed:x", "Bea", null, SessionTestKit.START));

        assertThatThrownBy(() -> account.update(ana.id(), new UpdateCommand("clave-segura-1", null, "bea@mail.com", null, null)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void keeps_the_password_policy_for_the_new_password() {
        assertThatThrownBy(() -> account.update(ana.id(), new UpdateCommand("clave-segura-1", null, null, null, "corta")))
                .isInstanceOf(InvalidUserDataException.class);
    }
}
