package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.application.port.in.GetUserProfileUseCase;
import com.photographynow.identity.domain.UserId;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
class UserController {

    private final GetUserProfileUseCase getUserProfile;

    UserController(GetUserProfileUseCase getUserProfile) {
        this.getUserProfile = getUserProfile;
    }

    /** Perfil de quien hace la petición: el usuario sale del token, nunca de la URL. */
    @GetMapping
    UserResponse me(@AuthenticationPrincipal Jwt token) {
        return UserResponse.from(getUserProfile.getProfile(UserId.of(token.getSubject())));
    }
}
