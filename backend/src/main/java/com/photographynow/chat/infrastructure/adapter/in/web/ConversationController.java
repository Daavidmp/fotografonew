package com.photographynow.chat.infrastructure.adapter.in.web;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.Paging;
import com.photographynow.chat.application.port.in.FindConversationByCorrectionUseCase;
import com.photographynow.chat.application.port.in.ListMessagesUseCase;
import com.photographynow.chat.application.port.in.ListMyConversationsUseCase;
import com.photographynow.chat.application.port.in.MarkConversationReadUseCase;
import com.photographynow.chat.application.port.in.OpenDirectConversationUseCase;
import com.photographynow.chat.application.port.in.SendMessageUseCase;
import com.photographynow.chat.application.port.in.SendPhotoMessageUseCase;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.MessageId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** El chat de quien hace la petición. Quien no participa en una conversación recibe 404, como si no existiera. */
@RestController
@RequestMapping("/api/conversations")
class ConversationController {

    private final ListMyConversationsUseCase listMine;
    private final FindConversationByCorrectionUseCase findByCorrection;
    private final ListMessagesUseCase listMessages;
    private final SendMessageUseCase sendMessage;
    private final MarkConversationReadUseCase markRead;
    private final OpenDirectConversationUseCase openDirect;
    private final SendPhotoMessageUseCase sendPhotoMessage;

    ConversationController(ListMyConversationsUseCase listMine, FindConversationByCorrectionUseCase findByCorrection,
                           ListMessagesUseCase listMessages, SendMessageUseCase sendMessage, MarkConversationReadUseCase markRead,
                           OpenDirectConversationUseCase openDirect, SendPhotoMessageUseCase sendPhotoMessage) {
        this.sendPhotoMessage = sendPhotoMessage;
        this.openDirect = openDirect;
        this.listMine = listMine;
        this.findByCorrection = findByCorrection;
        this.listMessages = listMessages;
        this.sendMessage = sendMessage;
        this.markRead = markRead;
    }

    /** Mis chats, el de actividad más reciente primero, con el último mensaje y los no leídos. */
    @GetMapping
    List<ConversationResponse> mine(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                                    @AuthenticationPrincipal Jwt token) {
        return listMine.list(userId(token), Paging.of(page, size)).stream().map(ConversationResponse::from).toList();
    }

    /**
     * Abre un chat con otra persona, cuando se quiera y sin ninguna corrección de por medio. Si ya hay uno entre las dos,
     * devuelve ese (lo abra quien lo abra). Al menos una de las dos personas tiene que ser del equipo.
     */
    @PostMapping
    ConversationResponse open(@Valid @RequestBody OpenConversationRequest body, @AuthenticationPrincipal Jwt token) {
        return ConversationResponse.from(openDirect.open(userId(token), body.userId()));
    }

    /** La conversación de una corrección (existe desde que un corrector la acepta). */
    @GetMapping("/by-correction/{correctionId}")
    ConversationResponse byCorrection(@PathVariable UUID correctionId, @AuthenticationPrincipal Jwt token) {
        return ConversationResponse.from(findByCorrection.find(userId(token), correctionId));
    }

    /**
     * Mensajes del más reciente al más antiguo. Para ir hacia atrás, se pasa como {@code before} el id del último
     * mensaje recibido.
     */
    @GetMapping("/{id}/messages")
    List<MessageResponse> messages(@PathVariable UUID id, @RequestParam(required = false) UUID before,
                                   @RequestParam(required = false) Integer size, @AuthenticationPrincipal Jwt token) {
        MessagePaging paging = MessagePaging.of(before == null ? null : new MessageId(before), size);
        return listMessages.list(userId(token), new ConversationId(id), paging).stream().map(MessageResponse::from).toList();   // con enlace a las fotos
    }

    /** Un mensaje de texto, o una foto propia (con pie de foto opcional) si se indica {@code photoId}. */
    @PostMapping("/{id}/messages")
    ResponseEntity<MessageResponse> send(@PathVariable UUID id, @Valid @RequestBody SendMessageRequest body,
                                         @AuthenticationPrincipal Jwt token) {
        MessageResponse response = body.photoId() == null
                ? MessageResponse.from(sendMessage.send(userId(token), new ConversationId(id), body.body()))
                : MessageResponse.from(sendPhotoMessage.send(userId(token), new ConversationId(id), body.photoId(), body.body()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void read(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        markRead.markRead(userId(token), new ConversationId(id));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
