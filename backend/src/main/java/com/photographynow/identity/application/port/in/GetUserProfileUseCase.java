package com.photographynow.identity.application.port.in;

import com.photographynow.identity.domain.User;
import com.photographynow.identity.domain.UserId;

/** Consultar el perfil de un usuario. */
public interface GetUserProfileUseCase {

    User getProfile(UserId id);
}
