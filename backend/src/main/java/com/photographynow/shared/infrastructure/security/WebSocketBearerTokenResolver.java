package com.photographynow.shared.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

/**
 * Lee el token de acceso de dos sitios:
 * <ol>
 *   <li>la cabecera {@code Authorization: Bearer ...} de siempre (apps móviles, curl, tests);</li>
 *   <li>en el apretón de manos de un WebSocket, la cabecera {@code Sec-WebSocket-Protocol: bearer, <token>}.</li>
 * </ol>
 * El segundo existe porque un navegador <b>no puede</b> poner cabeceras propias al abrir un WebSocket, y el token
 * no debe ir en la URL (acabaría en registros de servidores y proxies). Es el truco habitual: el cliente ofrece dos
 * "subprotocolos" y el servidor solo acepta {@code bearer} (ver {@code ChatRealtimeAdapter}), así que el token nunca
 * se devuelve ni se registra. Solo se mira en peticiones que piden la actualización a WebSocket.
 */
public class WebSocketBearerTokenResolver implements BearerTokenResolver {

    static final String BEARER_PROTOCOL = "bearer";
    private static final String PROTOCOL_HEADER = "Sec-WebSocket-Protocol";

    private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();

    @Override
    public String resolve(HttpServletRequest request) {
        String fromHeader = headerResolver.resolve(request);
        if (fromHeader != null || !isWebSocketUpgrade(request)) {
            return fromHeader;
        }
        return tokenFromSubprotocols(request.getHeader(PROTOCOL_HEADER));
    }

    private static boolean isWebSocketUpgrade(HttpServletRequest request) {
        return "websocket".equalsIgnoreCase(request.getHeader("Upgrade"));
    }

    /** {@code "bearer, <token>"} → el token; cualquier otra forma → nada. */
    private static String tokenFromSubprotocols(String header) {
        if (header == null) {
            return null;
        }
        String[] parts = header.split(",");
        if (parts.length != 2 || !BEARER_PROTOCOL.equals(parts[0].trim())) {
            return null;
        }
        String token = parts[1].trim();
        return token.isEmpty() ? null : token;
    }
}
