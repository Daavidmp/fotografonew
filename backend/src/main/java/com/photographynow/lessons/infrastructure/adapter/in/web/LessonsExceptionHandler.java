package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.LessonLockedException;
import com.photographynow.lessons.domain.LessonNotEditableException;
import com.photographynow.lessons.domain.LessonNotFoundException;
import com.photographynow.lessons.domain.NotAllowedToManageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de clases a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.lessons")
class LessonsExceptionHandler {

    @ExceptionHandler(InvalidLessonException.class)
    ProblemDetail invalid(InvalidLessonException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(LessonNotFoundException.class)
    ProblemDetail notFound(LessonNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Clase no encontrada", e.getMessage());
    }

    @ExceptionHandler(LessonLockedException.class)
    ProblemDetail locked(LessonLockedException e) {
        return problem(HttpStatus.FORBIDDEN, "Clase bloqueada", e.getMessage());
    }

    @ExceptionHandler(NotAllowedToManageException.class)
    ProblemDetail notAllowed(NotAllowedToManageException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    @ExceptionHandler(LessonNotEditableException.class)
    ProblemDetail notEditable(LessonNotEditableException e) {
        return problem(HttpStatus.CONFLICT, "Clase no editable", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
