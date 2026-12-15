package com.photographynow.chat.application.service;

import com.photographynow.chat.application.port.in.OpenCorrectionConversationUseCase;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.SaveConversationPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class OpenCorrectionConversationService implements OpenCorrectionConversationUseCase {

    private final LoadConversationPort loadConversation;
    private final SaveConversationPort saveConversation;
    private final Clock clock;

    OpenCorrectionConversationService(LoadConversationPort loadConversation, SaveConversationPort saveConversation, Clock clock) {
        this.loadConversation = loadConversation;
        this.saveConversation = saveConversation;
        this.clock = clock;
    }

    @Override
    public ConversationId open(Command command) {
        return loadConversation.findByCorrectionId(command.correctionId())
                .map(Conversation::id)   // idempotente: si ya existe, no se crea otra
                .orElseGet(() -> saveConversation.save(Conversation.openForCorrection(
                        command.correctionId(), command.studentId(), command.correctorId(), clock.instant())).id());
    }
}
