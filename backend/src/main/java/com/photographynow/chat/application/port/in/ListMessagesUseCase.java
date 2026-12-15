package com.photographynow.chat.application.port.in;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.domain.ConversationId;
import java.util.List;
import java.util.UUID;

/** Leer los mensajes de una conversación, del más reciente al más antiguo, con el enlace a las fotos adjuntas. */
public interface ListMessagesUseCase {

    /** @throws com.photographynow.chat.domain.ConversationNotFoundException si no existe o no participa */
    List<MessageView> list(UUID requesterId, ConversationId conversationId, MessagePaging paging);
}
