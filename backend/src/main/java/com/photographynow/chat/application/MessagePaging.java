package com.photographynow.chat.application;

import com.photographynow.chat.domain.MessageId;
import java.util.Optional;

/**
 * Página de mensajes por cursor: "los {@code size} anteriores a este mensaje". Es más estable que numerar páginas
 * en un chat donde llegan mensajes nuevos a cada rato (con números de página, un mensaje nuevo desplaza todo).
 *
 * @param before mensaje a partir del cual se quiere ir hacia atrás; vacío = desde el más reciente
 */
public record MessagePaging(Optional<MessageId> before, int size) {

    public static final int DEFAULT_SIZE = 30;
    public static final int MAX_SIZE = 100;

    public MessagePaging {
        size = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }

    public static MessagePaging of(MessageId before, Integer size) {
        return new MessagePaging(Optional.ofNullable(before), size == null ? DEFAULT_SIZE : size);
    }
}
