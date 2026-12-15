package com.photographynow.notifications.infrastructure.adapter.in.web;

import com.photographynow.notifications.application.Paging;
import com.photographynow.notifications.application.port.in.MarkNotificationsReadUseCase;
import com.photographynow.notifications.application.port.in.ReadNotificationsUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** La bandeja de quien hace la petición. La de otra persona responde 404, como si no existiera. */
@RestController
@RequestMapping("/api/notifications")
class NotificationController {

    private final ReadNotificationsUseCase read;
    private final MarkNotificationsReadUseCase mark;

    NotificationController(ReadNotificationsUseCase read, MarkNotificationsReadUseCase mark) {
        this.read = read;
        this.mark = mark;
    }

    /** Mis notificaciones, la más reciente primero (hasta 100 por página). */
    @GetMapping
    List<NotificationResponse> mine(@RequestParam(defaultValue = "false") boolean unreadOnly,
                                    @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                                    @AuthenticationPrincipal Jwt token) {
        return read.list(userId(token), unreadOnly, Paging.of(page, size)).stream().map(NotificationResponse::from).toList();
    }

    @GetMapping("/unread-count")
    UnreadCountResponse unreadCount(@AuthenticationPrincipal Jwt token) {
        return new UnreadCountResponse(read.unreadCount(userId(token)));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        mark.markRead(userId(token), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllRead(@AuthenticationPrincipal Jwt token) {
        mark.markAllRead(userId(token));
    }

    record UnreadCountResponse(long count) {
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
