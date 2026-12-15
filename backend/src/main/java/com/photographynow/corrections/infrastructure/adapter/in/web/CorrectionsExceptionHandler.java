package com.photographynow.corrections.infrastructure.adapter.in.web;

import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import com.photographynow.corrections.domain.InvalidCorrectionException;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import com.photographynow.corrections.domain.PhotoNotAvailableException;
import com.photographynow.corrections.domain.QuotaExceededException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de correcciones a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.corrections")
class CorrectionsExceptionHandler {

    @ExceptionHandler(InvalidCorrectionException.class)
    ProblemDetail invalid(InvalidCorrectionException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(PhotoNotAvailableException.class)
    ProblemDetail photoNotAvailable(PhotoNotAvailableException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Foto no disponible", e.getMessage());
    }

    @ExceptionHandler(CorrectionNotFoundException.class)
    ProblemDetail notFound(CorrectionNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Corrección no encontrada", e.getMessage());
    }

    @ExceptionHandler(CorrectionNotOpenException.class)
    ProblemDetail notOpen(CorrectionNotOpenException e) {
        return problem(HttpStatus.CONFLICT, "Corrección no disponible", e.getMessage());
    }

    @ExceptionHandler(QuotaExceededException.class)
    ProblemDetail quotaExceeded(QuotaExceededException e) {
        ProblemDetail problem = problem(HttpStatus.PAYMENT_REQUIRED, "Cupo mensual agotado", e.getMessage());
        problem.setProperty("quota", e.quota());
        return problem;
    }

    @ExceptionHandler(NotAllowedToCorrectException.class)
    ProblemDetail notAllowed(NotAllowedToCorrectException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
