package com.photographynow.identity.infrastructure.adapter.in.startup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.application.port.in.RegisterUserUseCase;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.Role;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

class LocalAdminSeederTest {

    private final List<RegisterUserUseCase.Command> registrations = new ArrayList<>();
    private final List<GrantRoleUseCase.Command> grants = new ArrayList<>();

    private LocalAdminSeeder seeder(boolean alreadyExists) {
        RegisterUserUseCase register = command -> {
            registrations.add(command);
            if (alreadyExists) {
                throw new EmailAlreadyRegisteredException(new Email(command.email()));
            }
            return null;   // el sembrador no usa el resultado
        };
        GrantRoleUseCase grant = grants::add;
        return new LocalAdminSeeder(register, grant, "admin@photographynow.local", "Admin123!");
    }

    @Test
    void creates_the_admin_account_and_grants_the_admin_role() {
        seeder(false).run(null);

        assertThat(registrations).singleElement().satisfies(command -> {
            assertThat(command.email()).isEqualTo("admin@photographynow.local");
            assertThat(command.password()).isEqualTo("Admin123!");
            assertThat(command.experienceLevel()).isEqualTo(ExperienceLevel.ADVANCED);
        });
        assertThat(grants).singleElement().satisfies(command -> {
            assertThat(command.email()).isEqualTo("admin@photographynow.local");
            assertThat(command.role()).isEqualTo(Role.ADMIN);
        });
    }

    @Test
    void a_second_startup_does_not_fail_when_the_account_already_exists_and_still_makes_sure_it_is_admin() {
        assertThatCode(() -> seeder(true).run(null)).doesNotThrowAnyException();

        assertThat(grants).singleElement().satisfies(command -> assertThat(command.role()).isEqualTo(Role.ADMIN));
    }

    @Test
    void only_exists_in_the_local_profile() {
        Profile profile = LocalAdminSeeder.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("local");
    }
}
