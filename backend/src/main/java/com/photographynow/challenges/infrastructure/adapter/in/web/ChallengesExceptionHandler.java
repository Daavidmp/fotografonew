package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.domain.AlreadySubmittedException;
import com.photographynow.challenges.domain.ChallengeLockedException;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.ChallengeStateException;
import com.photographynow.challenges.domain.InvalidChallengeException;
import com.photographynow.challenges.domain.PhotoNotAvailableException;
import com.photographynow.challenges.domain.StaffOnlyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de retos a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.challenges")
class ChallengesExceptionHandler {

    @ExceptionHandler(InvalidChallengeException.class)
    ProblemDetail invalid(InvalidChallengeException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(ChallengeNotFoundException.class)
    ProblemDetail notFound(ChallengeNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Reto no encontrado", e.getMessage());
    }

    @ExceptionHandler(ChallengeLockedException.class)
    ProblemDetail locked(ChallengeLockedException e) {
        return problem(HttpStatus.FORBIDDEN, "Reto bloqueado", e.getMessage());
    }

    @ExceptionHandler(StaffOnlyException.class)
    ProblemDetail staffOnly(StaffOnlyException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    @ExceptionHandler(PhotoNotAvailableException.class)
    ProblemDetail photoNotAvailable(PhotoNotAvailableException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Foto no disponible", e.getMessage());
    }

    @ExceptionHandler(AlreadySubmittedException.class)
    ProblemDetail alreadySubmitted(AlreadySubmittedException e) {
        return problem(HttpStatus.CONFLICT, "Reto ya enviado", e.getMessage());
    }

    @ExceptionHandler(ChallengeStateException.class)
    ProblemDetail wrongState(ChallengeStateException e) {
        return problem(HttpStatus.CONFLICT, "Estado no válido", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
