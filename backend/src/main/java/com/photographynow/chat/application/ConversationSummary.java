package com.photographynow.chat.application;

import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.Message;
import java.util.Optional;

/** Una conversación en la lista de chats: último mensaje y cuántos tiene sin leer quien la mira. */
public record ConversationSummary(Conversation conversation, Optional<Message> lastMessage, int unread) {
}
