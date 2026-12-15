package com.photographynow.chat.infrastructure.adapter.out.realtime;

import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.port.out.MessageEventsPort;
import com.photographynow.chat.domain.MessageKind;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.SubProtocolCapable;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

/**
 * Entrega mensajes nuevos a quien tenga el chat abierto, por WebSocket ({@code /ws/chat}).
 *
 * <ul>
 *   <li><b>Solo el servidor habla:</b> los mensajes se envían por la API REST (una única vía con todas sus
 *       validaciones) y el socket solo avisa. Lo que el cliente escriba por el socket se ignora.</li>
 *   <li><b>Identidad:</b> el apretón de manos lleva el mismo {@code Authorization: Bearer} que el resto de la API;
 *       sin token válido ni se abre. El socket se cierra cuando caduca ese token y el cliente reconecta con uno nuevo.</li>
 *   <li><b>Tras confirmar:</b> si el envío ocurre dentro de una transacción, el aviso sale al confirmarla; un mensaje
 *       que se deshace no llega a nadie.</li>
 *   <li><b>Sin garantías de entrega:</b> es un aviso. Al reconectar, el cliente se pone al día con la API.</li>
 * </ul>
 *
 * Los sockets viven en memoria de esta instancia: con varias instancias haría falta un bus (Redis, etc.).
 */
@Component
class ChatRealtimeAdapter extends TextWebSocketHandler implements MessageEventsPort, SubProtocolCapable {

    static final int MAX_CONNECTIONS_PER_USER = 5;
    private static final String USER_ATTRIBUTE = "userId";
    private static final Logger log = LoggerFactory.getLogger(ChatRealtimeAdapter.class);

    private record Connection(String sessionId, WebSocketSession session, Instant tokenExpiresAt) {
    }

    private final Map<UUID, List<Connection>> connections = new ConcurrentHashMap<>();
    private final JsonMapper json;
    private final Clock clock;

    ChatRealtimeAdapter(JsonMapper json, Clock clock) {
        this.json = json;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ conexiones

    /**
     * Un navegador no puede enviar {@code Authorization} al abrir un WebSocket y manda el token como segundo
     * "subprotocolo" ({@code ["bearer", token]}). Aquí solo se acepta {@code bearer}: el token no se devuelve.
     */
    @Override
    public List<String> getSubProtocols() {
        return List.of("bearer");
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        if (!(session.getPrincipal() instanceof JwtAuthenticationToken auth)) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Sin identidad"));
            return;
        }
        UUID user = UUID.fromString(auth.getName());
        session.getAttributes().put(USER_ATTRIBUTE, user);
        // Los envíos a un mismo socket no son seguros entre hilos: el decorador los ordena y limita lo que espera.
        Connection connection = new Connection(session.getId(),
                new ConcurrentWebSocketSessionDecorator(session, 2_000, 64 * 1024), auth.getToken().getExpiresAt());

        List<Connection> evicted = new java.util.ArrayList<>();
        connections.compute(user, (id, list) -> {
            List<Connection> mine = list == null ? new CopyOnWriteArrayList<>() : list;
            mine.add(connection);
            while (mine.size() > MAX_CONNECTIONS_PER_USER) {
                evicted.add(mine.remove(0));   // se echa la más antigua
            }
            return mine;
        });
        evicted.forEach(old -> close(old, "Demasiadas conexiones"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (session.getAttributes().get(USER_ATTRIBUTE) instanceof UUID user) {
            connections.computeIfPresent(user, (id, list) -> {
                list.removeIf(c -> c.sessionId().equals(session.getId()));
                return list.isEmpty() ? null : list;
            });
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Solo el servidor habla por este canal: se envía por la API REST.
    }

    /** Cierra los sockets cuyo token ya caducó; el cliente reconecta con uno renovado. */
    @Scheduled(fixedDelayString = "PT30S")
    void closeExpired() {
        Instant now = clock.instant();
        connections.values().forEach(list -> list.stream()
                .filter(c -> c.tokenExpiresAt() != null && !c.tokenExpiresAt().isAfter(now))
                .forEach(c -> close(c, "Token caducado")));
    }

    int openConnections() {
        return connections.values().stream().mapToInt(List::size).sum();
    }

    // ------------------------------------------------------------------ avisos

    @Override
    public void messageSent(Collection<UUID> recipients, MessageView view) {
        try {
            TextMessage payload = new TextMessage(json.writeValueAsString(Event.messageCreated(view)));
            Collection<UUID> to = new LinkedHashSet<>(recipients);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        deliver(to, payload);
                    }
                });
            } else {
                deliver(to, payload);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudo avisar en tiempo real de un mensaje; se leerá por la API", e);   // nunca rompe el envío
        }
    }

    private void deliver(Collection<UUID> recipients, TextMessage payload) {
        for (UUID recipient : recipients) {
            for (Connection connection : connections.getOrDefault(recipient, List.of())) {
                try {
                    connection.session().sendMessage(payload);
                } catch (Exception e) {
                    log.debug("Socket de {} no responde; se cierra", recipient, e);
                    close(connection, "No responde");
                }
            }
        }
    }

    private void close(Connection connection, String reason) {
        try {
            connection.session().close(CloseStatus.POLICY_VIOLATION.withReason(reason));
        } catch (Exception ignored) {
            // ya estaba cerrado
        }
    }

    // ------------------------------------------------------------------ formato del aviso

    record Event(String type, String conversationId, Body message) {

        static Event messageCreated(MessageView view) {
            var m = view.message();
            Photo photo = view.photo()
                    .map(link -> new Photo(m.photoId().toString(), link.url(), link.expiresAt())).orElse(null);
            return new Event("message.created", m.conversationId().toString(),
                    new Body(m.id().toString(), m.senderId().toString(), m.kind(), m.body(), photo, m.createdAt()));
        }
    }

    record Body(String id, String senderId, MessageKind kind, String body, Photo photo, Instant createdAt) {
    }

    record Photo(String id, String url, Instant expiresAt) {
    }
}
