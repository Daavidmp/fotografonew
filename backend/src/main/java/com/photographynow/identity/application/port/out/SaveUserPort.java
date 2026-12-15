package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.User;

public interface SaveUserPort {

    /**
     * Guarda el usuario (alta o cambios).
     *
     * @throws com.photographynow.identity.domain.EmailAlreadyRegisteredException si otro usuario ya tiene ese correo
     */
    User save(User user);
}
