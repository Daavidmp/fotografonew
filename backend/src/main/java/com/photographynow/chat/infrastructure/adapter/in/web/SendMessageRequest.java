package com.photographynow.chat.infrastructure.adapter.in.web;

import java.util.UUID;

/**
 * Un mensaje de texto ({@code body}) o una foto ({@code photoId}, con {@code body} como pie de foto opcional).
 * Que falte todo, o que el texto esté vacío o sea demasiado largo, lo decide el dominio.
 *
 * @param photoId identificador de una foto propia, subida antes con {@code POST /api/photos}
 */
record SendMessageRequest(String body, UUID photoId) {
}
