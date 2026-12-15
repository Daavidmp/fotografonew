package com.photographynow.chat.infrastructure.adapter.out.realtime;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Publica {@code /ws/chat}. La ruta cae bajo "cualquier otra petición exige token" de la seguridad compartida, así
 * que el apretón de manos sin {@code Authorization: Bearer} válido se rechaza con 401 antes de abrir el socket.
 * No se permiten otros orígenes: un navegador de otra web no puede abrirlo (la app móvil no envía {@code Origin}).
 */
@Configuration
@EnableWebSocket
@EnableScheduling
class RealtimeConfiguration implements WebSocketConfigurer {

    private final ChatRealtimeAdapter handler;

    RealtimeConfiguration(ChatRealtimeAdapter handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/chat");
    }
}
