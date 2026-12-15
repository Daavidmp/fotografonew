package com.photographynow.chat.infrastructure.adapter.in.web;

import com.photographynow.chat.domain.AttachmentNotAvailableException;
import com.photographynow.chat.domain.ChatNotAllowedException;
import com.photographynow.chat.domain.ChatPartnerNotFoundException;
import com.photographynow.chat.domain.ConversationNotFoundException;
import com.photographynow.chat.domain.InvalidConversationException;
import com.photographynow.chat.domain.InvalidMessageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del dominio del chat a respuestas HTTP (ProblemDetail, RFC 9457). */
@RestControllerAdvice(basePackages = "com.photographynow.chat")
class ChatExceptionHandler {

    @ExceptionHandler(InvalidMessageException.class)
    ProblemDetail invalidMessage(InvalidMessageException e) {
        return problem(HttpStatus.BAD_REQUEST, "Mensaje no válido", e.getMessage());
    }

    @ExceptionHandler(InvalidConversationException.class)
    ProblemDetail invalidConversation(InvalidConversationException e) {
        return problem(HttpStatus.BAD_REQUEST, "Conversación no válida", e.getMessage());
    }

    @ExceptionHandler(ConversationNotFoundException.class)
    ProblemDetail notFound(ConversationNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Conversación no encontrada", e.getMessage());
    }

    @ExceptionHandler(AttachmentNotAvailableException.class)
    ProblemDetail attachmentNotAvailable(AttachmentNotAvailableException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Foto no disponible", e.getMessage());
    }

    @ExceptionHandler(ChatPartnerNotFoundException.class)
    ProblemDetail partnerNotFound(ChatPartnerNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Persona no encontrada", e.getMessage());
    }

    @ExceptionHandler(ChatNotAllowedException.class)
    ProblemDetail notAllowed(ChatNotAllowedException e) {
        return problem(HttpStatus.FORBIDDEN, "No permitido", e.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
