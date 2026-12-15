package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.domain.InvalidReferenceException;
import com.photographynow.references.domain.PhotoNotAvailableException;
import com.photographynow.references.domain.ReferenceNotFoundException;
import com.photographynow.references.domain.ReferenceStateException;
import com.photographynow.references.domain.StaffOnlyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de referencias a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.references")
class ReferencesExceptionHandler {

    @ExceptionHandler(InvalidReferenceException.class)
    ProblemDetail invalid(InvalidReferenceException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(ReferenceNotFoundException.class)
    ProblemDetail notFound(ReferenceNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Referencia no encontrada", e.getMessage());
    }

    @ExceptionHandler(StaffOnlyException.class)
    ProblemDetail staffOnly(StaffOnlyException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    @ExceptionHandler(PhotoNotAvailableException.class)
    ProblemDetail photoNotAvailable(PhotoNotAvailableException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Foto no disponible", e.getMessage());
    }

    @ExceptionHandler(ReferenceStateException.class)
    ProblemDetail wrongState(ReferenceStateException e) {
        return problem(HttpStatus.CONFLICT, "Estado no válido", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
