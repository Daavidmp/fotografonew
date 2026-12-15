package com.photographynow.chat.application.port.out;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.Message;
import java.util.List;

public interface LoadMessagesPort {

    /**
     * Mensajes de la conversación del más reciente al más antiguo, empezando justo antes de {@code paging.before()}
     * (si lo hay). Si ese mensaje no pertenece a la conversación, devuelve una lista vacía.
     */
    List<Message> findPage(ConversationId conversationId, MessagePaging paging);
}
