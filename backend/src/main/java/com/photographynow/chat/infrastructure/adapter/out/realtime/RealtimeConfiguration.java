package com.photographynow.chat.infrastructure.adapter.out.realtime;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Publica {@code /ws/chat}. La ruta cae bajo "cualquier otra petición exige token" de la seguridad compartida, así
 * que el apretón de manos sin {@code Authorization: Bearer} válido se rechaza con 401 antes de abrir el socket.
 * Solo el mismo origen y los de {@code app.web.allowed-origins} (la web publicada aparte): un navegador de otra web no
 * puede abrirlo (la app móvil no envía {@code Origin}).
 */
@Configuration
@EnableWebSocket
@EnableScheduling
class RealtimeConfiguration implements WebSocketConfigurer {

    private final ChatRealtimeAdapter handler;
    private final List<String> allowedOrigins;

    RealtimeConfiguration(ChatRealtimeAdapter handler,
                          @Value("${app.web.allowed-origins:}") List<String> allowedOrigins) {
        this.handler = handler;
        this.allowedOrigins = allowedOrigins.stream().map(String::trim).filter(o -> !o.isEmpty()).toList();
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/chat").setAllowedOriginPatterns(allowedOrigins.toArray(String[]::new));
    }
}
