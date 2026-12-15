package com.photographynow.chat.application.port.in;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.Paging;
import java.util.List;
import java.util.UUID;

/** Mis conversaciones, la de actividad más reciente primero, con su último mensaje y los mensajes sin leer. */
public interface ListMyConversationsUseCase {

    List<ConversationSummary> list(UUID userId, Paging paging);
}
