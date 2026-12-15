package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.application.port.in.AuthenticateUserUseCase;
import com.photographynow.identity.application.port.in.LogoutUseCase;
import com.photographynow.identity.application.port.in.RefreshSessionUseCase;
import com.photographynow.identity.application.port.in.RegisterUserUseCase;
import com.photographynow.identity.domain.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final RegisterUserUseCase registerUser;
    private final AuthenticateUserUseCase authenticateUser;
    private final RefreshSessionUseCase refreshSession;
    private final LogoutUseCase logoutUser;

    AuthController(RegisterUserUseCase registerUser, AuthenticateUserUseCase authenticateUser,
                   RefreshSessionUseCase refreshSession, LogoutUseCase logoutUser) {
        this.registerUser = registerUser;
        this.authenticateUser = authenticateUser;
        this.refreshSession = refreshSession;
        this.logoutUser = logoutUser;
    }

    @PostMapping("/register")
    ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = registerUser.register(new RegisterUserUseCase.Command(
                request.email(), request.password(), request.displayName(), request.experienceLevel()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(user));
    }

    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request,
                        @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        return TokenResponse.from(authenticateUser.authenticate(
                new AuthenticateUserUseCase.Command(request.email(), request.password(), userAgent)));
    }

    @PostMapping("/refresh")
    TokenResponse refresh(@Valid @RequestBody RefreshRequest request,
                          @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        return TokenResponse.from(refreshSession.refresh(
                new RefreshSessionUseCase.Command(request.refreshToken(), userAgent)));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest request) {
        logoutUser.logout(request.refreshToken());
    }
}
