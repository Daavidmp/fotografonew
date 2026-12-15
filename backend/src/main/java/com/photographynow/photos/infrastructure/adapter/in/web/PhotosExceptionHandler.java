package com.photographynow.photos.infrastructure.adapter.in.web;

import com.photographynow.photos.domain.PhotoNotFoundException;
import com.photographynow.photos.domain.PhotoTooLargeException;
import com.photographynow.photos.domain.UnsupportedImageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio de fotos a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.photos")
class PhotosExceptionHandler {

    @ExceptionHandler(UnsupportedImageException.class)
    ProblemDetail unsupportedImage(UnsupportedImageException e) {
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Imagen no válida", e.getMessage());
    }

    @ExceptionHandler(PhotoTooLargeException.class)
    ProblemDetail tooLarge(PhotoTooLargeException e) {
        return problem(HttpStatus.CONTENT_TOO_LARGE, "Foto demasiado grande", e.getMessage());
    }

    @ExceptionHandler(PhotoNotFoundException.class)
    ProblemDetail notFound(PhotoNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Foto no encontrada", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
