package com.photographynow.notifications.infrastructure.adapter.in.web;

import com.photographynow.notifications.domain.InvalidDeviceException;
import com.photographynow.notifications.domain.NotificationNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de notificaciones a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.notifications")
class NotificationExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    ProblemDetail notFound(NotificationNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Notificación no encontrada", e.getMessage());
    }

    @ExceptionHandler(InvalidDeviceException.class)
    ProblemDetail invalidDevice(InvalidDeviceException e) {
        return problem(HttpStatus.BAD_REQUEST, "Dispositivo no válido", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
