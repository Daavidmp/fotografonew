package com.photographynow.chat.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** @param userId la persona con la que se quiere hablar */
record OpenConversationRequest(@NotNull UUID userId) {
}
