package com.photographynow.corrections.infrastructure.adapter.out.chat;

import com.photographynow.chat.application.port.in.OpenCorrectionConversationUseCase;
import com.photographynow.corrections.application.port.out.CorrectionChatPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde el contexto de correcciones toca el del chat, y solo a través de su puerto público
 * ({@link OpenCorrectionConversationUseCase}). Si el chat pasa a ser un servicio aparte, solo cambia esta clase.
 */
@Component
class CorrectionChatAdapter implements CorrectionChatPort {

    private final OpenCorrectionConversationUseCase openConversation;

    CorrectionChatAdapter(OpenCorrectionConversationUseCase openConversation) {
        this.openConversation = openConversation;
    }

    @Override
    public void openConversation(UUID correctionId, UUID studentId, UUID correctorId) {
        openConversation.open(new OpenCorrectionConversationUseCase.Command(correctionId, studentId, correctorId));
    }
}
