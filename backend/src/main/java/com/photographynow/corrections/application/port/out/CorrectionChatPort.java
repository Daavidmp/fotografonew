package com.photographynow.corrections.application.port.out;

import java.util.UUID;

/** Lo que este contexto necesita del chat, que vive en otro contexto. */
public interface CorrectionChatPort {

    /**
     * Abre la conversación entre la alumna y el corrector. Se llama dentro de la misma transacción que acepta
     * la corrección: si abrirla falla, la aceptación también se deshace, y no puede haber una corrección
     * en curso sin chat. Es idempotente.
     */
    void openConversation(UUID correctionId, UUID studentId, UUID correctorId);
}
