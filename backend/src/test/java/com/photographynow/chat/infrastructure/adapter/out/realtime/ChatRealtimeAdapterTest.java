package com.photographynow.chat.infrastructure.adapter.out.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.json.JsonMapper;

/** Lo que no se ve desde fuera: caducidad de tokens, límite de conexiones y limpieza al cerrar. */
class ChatRealtimeAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final ChatRealtimeAdapter adapter =
            new ChatRealtimeAdapter(JsonMapper.builder().build(), Clock.fixed(NOW, ZoneOffset.UTC));

    private WebSocketSession socket(UUID user, Instant tokenExpires) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(user.toString())
                .issuedAt(NOW.minusSeconds(60)).expiresAt(tokenExpires).build();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(UUID.randomUUID().toString());
        when(session.getPrincipal()).thenReturn(new JwtAuthenticationToken(jwt));
        when(session.getAttributes()).thenReturn(new java.util.HashMap<>(Map.of()));
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    @Test
    void only_sockets_with_an_expired_token_are_closed() throws Exception {
        UUID user = UUID.randomUUID();
        WebSocketSession expired = socket(user, NOW.minusSeconds(1));
        WebSocketSession valid = socket(user, NOW.plusSeconds(600));
        adapter.afterConnectionEstablished(expired);
        adapter.afterConnectionEstablished(valid);

        adapter.closeExpired();

        verify(expired).close(any(CloseStatus.class));
        verify(valid, never()).close(any(CloseStatus.class));
    }

    @Test
    void the_oldest_connection_is_dropped_beyond_the_limit_per_user() throws Exception {
        UUID user = UUID.randomUUID();
        List<WebSocketSession> sockets = new java.util.ArrayList<>();
        for (int i = 0; i <= ChatRealtimeAdapter.MAX_CONNECTIONS_PER_USER; i++) {
            WebSocketSession s = socket(user, NOW.plusSeconds(600));
            sockets.add(s);
            adapter.afterConnectionEstablished(s);
        }

        verify(sockets.getFirst()).close(any(CloseStatus.class));
        verify(sockets.getLast(), never()).close(any(CloseStatus.class));
    }

    @Test
    void a_closed_socket_is_forgotten_and_the_user_entry_disappears() throws Exception {
        WebSocketSession s = socket(UUID.randomUUID(), NOW.plusSeconds(600));
        adapter.afterConnectionEstablished(s);
        assertThat(adapter.openConnections()).isEqualTo(1);

        adapter.afterConnectionClosed(s, CloseStatus.NORMAL);

        assertThat(adapter.openConnections()).isZero();
    }

    @Test
    void a_connection_without_a_jwt_identity_is_closed_at_once() throws Exception {
        WebSocketSession anonymous = mock(WebSocketSession.class);
        when(anonymous.getPrincipal()).thenReturn(null);

        adapter.afterConnectionEstablished(anonymous);

        verify(anonymous).close(any(CloseStatus.class));
        assertThat(adapter.openConnections()).isZero();
    }
}
