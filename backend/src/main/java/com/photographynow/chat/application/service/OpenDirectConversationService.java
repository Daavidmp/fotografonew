package com.photographynow.chat.application.service;

import com.photographynow.chat.application.ChatPerson;
import com.photographynow.chat.application.port.in.OpenDirectConversationUseCase;
import com.photographynow.chat.application.port.out.ChatDirectoryPort;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.SaveConversationPort;
import com.photographynow.chat.domain.ChatNotAllowedException;
import com.photographynow.chat.domain.ChatPartnerNotFoundException;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.DirectConversationAlreadyExistsException;
import com.photographynow.chat.domain.InvalidConversationException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * No lleva {@code @Transactional} a propósito. Si dos personas abren el chat a la vez, la segunda inserción choca con
 * el índice único; en PostgreSQL eso deja abortada la transacción en curso, así que el reintento (buscar la que
 * ganó) tiene que ocurrir fuera de ella. Cada operación del puerto ya es atómica por su cuenta.
 */
@Service
class OpenDirectConversationService implements OpenDirectConversationUseCase {

    private final LoadConversationPort loadConversation;
    private final SaveConversationPort saveConversation;
    private final ChatDirectoryPort directory;
    private final Clock clock;

    OpenDirectConversationService(LoadConversationPort loadConversation, SaveConversationPort saveConversation,
                                  ChatDirectoryPort directory, Clock clock) {
        this.loadConversation = loadConversation;
        this.saveConversation = saveConversation;
        this.directory = directory;
        this.clock = clock;
    }

    @Override
    public Conversation open(UUID requesterId, UUID otherUserId) {
        if (requesterId.equals(otherUserId)) {
            throw new InvalidConversationException("No puedes abrir un chat contigo");
        }
        // Si ya existe, se devuelve sin más: ambas personas ya participan y nada de lo que cambie después lo impide.
        return loadConversation.findDirectBetween(requesterId, otherUserId)
                .orElseGet(() -> createChecked(requesterId, otherUserId));
    }

    private Conversation createChecked(UUID requesterId, UUID otherUserId) {
        ChatPerson other = directory.find(otherUserId).filter(ChatPerson::active).orElseThrow(ChatPartnerNotFoundException::new);
        ChatPerson me = directory.find(requesterId).filter(ChatPerson::active).orElseThrow(ChatNotAllowedException::new);
        if (!me.staff() && !other.staff()) {
            throw new ChatNotAllowedException();
        }
        try {
            return saveConversation.save(Conversation.openDirect(requesterId, otherUserId, clock.instant()));
        } catch (DirectConversationAlreadyExistsException lostTheRace) {
            return loadConversation.findDirectBetween(requesterId, otherUserId).orElseThrow(() -> lostTheRace);
        }
    }
}
