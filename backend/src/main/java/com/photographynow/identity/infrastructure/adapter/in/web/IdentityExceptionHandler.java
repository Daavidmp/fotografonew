package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.InvalidCredentialsException;
import com.photographynow.identity.domain.InvalidRefreshTokenException;
import com.photographynow.identity.domain.InvalidUserDataException;
import com.photographynow.identity.domain.UserNotFoundException;
import com.photographynow.identity.domain.WrongPasswordException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de identidad a respuestas HTTP (formato ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.identity")
class IdentityExceptionHandler {

    @ExceptionHandler(InvalidUserDataException.class)
    ProblemDetail invalidData(InvalidUserDataException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    ProblemDetail emailTaken(EmailAlreadyRegisteredException e) {
        return problem(HttpStatus.CONFLICT, "Correo ya registrado", e.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials(InvalidCredentialsException e) {
        return problem(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas", e.getMessage());
    }

    @ExceptionHandler(WrongPasswordException.class)
    ProblemDetail wrongPassword(WrongPasswordException e) {
        return problem(HttpStatus.FORBIDDEN, "Contraseña incorrecta", e.getMessage());
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ProblemDetail invalidRefreshToken(InvalidRefreshTokenException e) {
        return problem(HttpStatus.UNAUTHORIZED, "Sesión no válida", e.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    ProblemDetail userNotFound(UserNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Usuario no encontrado", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
