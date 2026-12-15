package com.photographynow.chat.application.port.in;

import com.photographynow.chat.domain.ConversationId;
import java.util.UUID;

/**
 * Abrir la conversación de una corrección. Pensado para ser llamado por <b>otro contexto</b> (correcciones, al
 * aceptar una): no está expuesto por HTTP. Es idempotente: si la conversación ya existe, devuelve esa.
 */
public interface OpenCorrectionConversationUseCase {

    ConversationId open(Command command);

    record Command(UUID correctionId, UUID studentId, UUID correctorId) {
    }
}
