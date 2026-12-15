package com.photographynow.identity.infrastructure.adapter.in.startup;

import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.application.port.in.RegisterUserUseCase;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Crea un administrador de pruebas al arrancar, SOLO en el perfil "local".
 * <p>
 * Su contraseña está en el repositorio, así que es pública: por eso vive aquí y no en una migración de la
 * base de datos (una migración se ejecutaría también en producción). Un {@code ArchitectureTest} exige que
 * toda clase "Seeder" lleve {@code @Profile}.
 * <p>
 * Pasa por los casos de uso normales (alta y concesión de rol), así que la contraseña se guarda cifrada
 * igual que la de cualquier usuario. Es idempotente: si ya existe, no hace nada.
 */
@Component
@Profile("local")
class LocalAdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalAdminSeeder.class);

    private final RegisterUserUseCase registerUser;
    private final GrantRoleUseCase grantRole;
    private final String email;
    private final String password;

    LocalAdminSeeder(RegisterUserUseCase registerUser, GrantRoleUseCase grantRole,
                     @Value("${app.dev.admin.email}") String email,
                     @Value("${app.dev.admin.password}") String password) {
        this.registerUser = registerUser;
        this.grantRole = grantRole;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            registerUser.register(new RegisterUserUseCase.Command(email, password, "Admin", ExperienceLevel.ADVANCED));
        } catch (EmailAlreadyRegisteredException alreadyThere) {
            // ya se creó en otro arranque
        }
        grantRole.grant(new GrantRoleUseCase.Command(email, Role.ADMIN));
        log.info("Administrador de desarrollo listo: {} (solo perfil local)", email);
    }
}
