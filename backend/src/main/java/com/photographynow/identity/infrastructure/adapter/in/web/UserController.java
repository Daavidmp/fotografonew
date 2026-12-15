package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.application.port.in.GetUserProfileUseCase;
import com.photographynow.identity.application.port.in.ManageAccountUseCase;
import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.UserId;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
class UserController {

    private final GetUserProfileUseCase getUserProfile;
    private final ManageAccountUseCase manageAccount;

    UserController(GetUserProfileUseCase getUserProfile, ManageAccountUseCase manageAccount) {
        this.getUserProfile = getUserProfile;
        this.manageAccount = manageAccount;
    }

    /** Perfil de quien hace la petición: el usuario sale del token, nunca de la URL. */
    @GetMapping
    UserResponse me(@AuthenticationPrincipal Jwt token) {
        return UserResponse.from(getUserProfile.getProfile(UserId.of(token.getSubject())));
    }

    /** {@code POST /api/me/verify-password}: 204 si la contraseña es la suya, 403 si no. */
    @PostMapping("/verify-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyPassword(@AuthenticationPrincipal Jwt token, @RequestBody PasswordRequest request) {
        manageAccount.verifyPassword(UserId.of(token.getSubject()), request.password());
    }

    /** {@code PATCH /api/me}: cambia lo que venga no nulo, siempre con la contraseña actual. */
    @PatchMapping
    UserResponse update(@AuthenticationPrincipal Jwt token, @RequestBody UpdateAccountRequest request) {
        return UserResponse.from(manageAccount.update(UserId.of(token.getSubject()),
                new ManageAccountUseCase.UpdateCommand(request.currentPassword(), request.displayName(), request.email(),
                        request.experienceLevel(), request.newPassword())));
    }

    record PasswordRequest(String password) {
    }

    record UpdateAccountRequest(String currentPassword, String displayName, String email,
                                ExperienceLevel experienceLevel, String newPassword) {
    }
}
