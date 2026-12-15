package com.photographynow.identity.application.port.in;

import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;

/** La propia cuenta: todo pide la contraseña actual, también con la sesión abierta. */
public interface ManageAccountUseCase {

    /**
     * Comprueba la contraseña de quien tiene la sesión, para enseñarle sus datos.
     *
     * @throws com.photographynow.identity.domain.WrongPasswordException si no coincide
     */
    void verifyPassword(UserId userId, String password);

    /**
     * Cambia lo que venga no nulo, todo o nada.
     *
     * @throws com.photographynow.identity.domain.WrongPasswordException si la contraseña actual no coincide
     * @throws com.photographynow.identity.domain.EmailAlreadyRegisteredException si el correo nuevo es de otra cuenta
     */
    User update(UserId userId, UpdateCommand command);

    record UpdateCommand(String currentPassword, String displayName, String email, ExperienceLevel experienceLevel,
                         String newPassword) {
    }
}
