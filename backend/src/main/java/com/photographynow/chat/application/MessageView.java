package com.photographynow.chat.application;

import com.photographynow.chat.domain.Message;
import java.util.Optional;

/**
 * Un mensaje tal como se lo enseña a quien lo lee. {@code photo} solo tiene valor en los mensajes de imagen cuya
 * foto sigue existiendo; si quien la envió la borró después, queda vacío y el mensaje se muestra sin ella.
 */
public record MessageView(Message message, Optional<PhotoLink> photo) {

    public static MessageView textOnly(Message message) {
        return new MessageView(message, Optional.empty());
    }
}
