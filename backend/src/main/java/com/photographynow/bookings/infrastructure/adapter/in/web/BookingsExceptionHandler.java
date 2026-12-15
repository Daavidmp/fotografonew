package com.photographynow.bookings.infrastructure.adapter.in.web;

import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingForbiddenException;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.BookingRuleException;
import com.photographynow.bookings.domain.InvalidBookingDataException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de reservas a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.bookings")
class BookingsExceptionHandler {

    @ExceptionHandler(InvalidBookingDataException.class)
    ProblemDetail invalid(InvalidBookingDataException e) {
        return problem(HttpStatus.BAD_REQUEST, "Datos no válidos", e.getMessage());
    }

    @ExceptionHandler(BookingForbiddenException.class)
    ProblemDetail forbidden(BookingForbiddenException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    @ExceptionHandler(BookingNotFoundException.class)
    ProblemDetail notFound(BookingNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "No encontrado", e.getMessage());
    }

    @ExceptionHandler(BookingConflictException.class)
    ProblemDetail conflict(BookingConflictException e) {
        return problem(HttpStatus.CONFLICT, "Conflicto", e.getMessage());
    }

    @ExceptionHandler(BookingRuleException.class)
    ProblemDetail rule(BookingRuleException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "No se puede hacer", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
