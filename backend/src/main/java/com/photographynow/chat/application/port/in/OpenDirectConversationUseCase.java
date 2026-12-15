package com.photographynow.chat.application.port.in;

import com.photographynow.chat.domain.Conversation;
import java.util.UUID;

/** Abrir (o recuperar) un chat con otra persona, cuando se quiera y sin ninguna corrección de por medio. */
public interface OpenDirectConversationUseCase {

    /**
     * Es idempotente: si ya hay un chat entre las dos personas, devuelve ese, lo abra quien lo abra.
     *
     * @throws com.photographynow.chat.domain.InvalidConversationException si se intenta abrir un chat con una misma
     * @throws com.photographynow.chat.domain.ChatPartnerNotFoundException si la otra persona no existe o no está activa
     * @throws com.photographynow.chat.domain.ChatNotAllowedException      si ninguna de las dos es del equipo
     */
    Conversation open(UUID requesterId, UUID otherUserId);
}
