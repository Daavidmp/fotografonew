package com.photographynow.chat.application.port.in;

import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.domain.ConversationId;
import java.util.UUID;

/**
 * Enviar una foto (una captura, por ejemplo) a una conversación. La foto se sube antes con la API de fotos y aquí
 * solo se indica su identificador; así el archivo pasa por las mismas validaciones (formato, tamaño) que cualquier otro.
 */
public interface SendPhotoMessageUseCase {

    /**
     * @param caption texto al pie de la foto; opcional
     * @throws com.photographynow.chat.domain.ConversationNotFoundException  si no existe o no participa
     * @throws com.photographynow.chat.domain.AttachmentNotAvailableException si la foto no existe, está borrada o no es suya
     * @throws com.photographynow.chat.domain.InvalidMessageException         si el pie de foto es demasiado largo
     */
    MessageView send(UUID senderId, ConversationId conversationId, UUID photoId, String caption);
}
