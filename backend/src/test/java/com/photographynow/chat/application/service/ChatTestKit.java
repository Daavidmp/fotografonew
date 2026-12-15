package com.photographynow.chat.application.service;

import com.photographynow.chat.application.ChatPerson;
import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.Paging;
import com.photographynow.chat.application.PhotoLink;
import com.photographynow.chat.application.port.out.ChatDirectoryPort;
import com.photographynow.chat.application.port.out.ChatNotificationsPort;
import com.photographynow.chat.application.port.out.ChatPhotosPort;
import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.port.out.ListConversationsPort;
import com.photographynow.chat.application.port.out.MessageEventsPort;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.LoadMessagesPort;
import com.photographynow.chat.application.port.out.MarkReadPort;
import com.photographynow.chat.application.port.out.SaveConversationPort;
import com.photographynow.chat.application.port.out.SaveMessagePort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationKind;
import com.photographynow.chat.domain.DirectConversationAlreadyExistsException;
import com.photographynow.chat.domain.Message;
import com.photographynow.chat.domain.MessageId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso del chat. */
class ChatTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    final MutableClock clock = new MutableClock(START);
    final InMemoryChat chat = new InMemoryChat();

    final OpenCorrectionConversationService open = new OpenCorrectionConversationService(chat, chat, clock);
    final FindConversationByCorrectionService find = new FindConversationByCorrectionService(chat);
    final RecordingEvents events = new RecordingEvents();
    final RecordingNotifications notifications = new RecordingNotifications();
    final SendMessageService send = new SendMessageService(chat, chat, chat, events, notifications, clock);
    final FakeChatPhotos photos = new FakeChatPhotos();
    final ListMessagesService listMessages = new ListMessagesService(chat, chat, photos);
    final SendPhotoMessageService sendPhoto = new SendPhotoMessageService(chat, photos, chat, chat, events, notifications, clock);
    final ListMyConversationsService listMine = new ListMyConversationsService(chat);
    final MarkConversationReadService markRead = new MarkConversationReadService(chat, chat, clock);

    final FakeDirectory directory = new FakeDirectory();
    final OpenDirectConversationService openDirect = new OpenDirectConversationService(chat, chat, directory, clock);

    final UUID ana = UUID.randomUUID();
    final UUID angel = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();

    ChatTestKit() {
        directory.add(ana, false, true);     // alumna
        directory.add(luis, false, true);    // otra alumna
        directory.add(angel, true, true);    // corrector
    }

    /** La conversación de una corrección de Ana, llevada por Ángel. */
    ConversationId conversationOfAnaAndAngel() {
        return open.open(new com.photographynow.chat.application.port.in.OpenCorrectionConversationUseCase.Command(
                UUID.randomUUID(), ana, angel));
    }

    /** Escribe un mensaje y deja pasar un segundo, para que cada uno tenga su propia hora. */
    Message say(UUID who, ConversationId conversation, String text) {
        Message message = send.send(who, conversation, text);
        clock.advance(Duration.ofSeconds(1));
        return message;
    }

    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Anota los avisos de bandeja/push que se habrían enviado. */
    static class RecordingNotifications implements ChatNotificationsPort {
        record Sent(UUID recipient, UUID conversationId, UUID sender, boolean photo) {
        }

        final List<Sent> sent = new ArrayList<>();

        @Override
        public void newMessage(UUID recipientId, UUID conversationId, UUID senderId, boolean photo) {
            sent.add(new Sent(recipientId, conversationId, senderId, photo));
        }
    }

    /** Anota los avisos en tiempo real que se habrían enviado. */
    static class RecordingEvents implements MessageEventsPort {
        record Sent(java.util.Set<UUID> recipients, MessageView message) {
        }

        final List<Sent> sent = new ArrayList<>();

        @Override
        public void messageSent(java.util.Collection<UUID> recipients, MessageView message) {
            sent.add(new Sent(java.util.Set.copyOf(recipients), message));
        }
    }

    /** Fotos de mentira: de quién es cada una y si sigue existiendo. */
    static class FakeChatPhotos implements ChatPhotosPort {
        private final Map<UUID, UUID> ownerByPhoto = new HashMap<>();
        private final java.util.Set<UUID> deleted = new java.util.HashSet<>();

        UUID newPhotoOf(UUID owner) {
            UUID id = UUID.randomUUID();
            ownerByPhoto.put(id, owner);
            return id;
        }

        void delete(UUID photoId) {
            deleted.add(photoId);
        }

        @Override
        public boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId) {
            return !deleted.contains(photoId) && ownerId.equals(ownerByPhoto.get(photoId));
        }

        @Override
        public Optional<PhotoLink> linkFor(UUID photoId) {
            if (deleted.contains(photoId) || !ownerByPhoto.containsKey(photoId)) {
                return Optional.empty();
            }
            return Optional.of(new PhotoLink("https://archivos.test/" + photoId + "?firma=abc", START.plusSeconds(600)));
        }
    }

    /** Directorio de personas de mentira: quién existe, si es del equipo y si está activa. */
    static class FakeDirectory implements ChatDirectoryPort {
        private final Map<UUID, ChatPerson> people = new HashMap<>();

        void add(UUID id, boolean staff, boolean active) {
            people.put(id, new ChatPerson(id, staff, active));
        }

        @Override
        public Optional<ChatPerson> find(UUID userId) {
            return Optional.ofNullable(people.get(userId));
        }
    }

    /** Un único almacén en memoria que cumple todos los puertos de salida del chat. */
    static class InMemoryChat implements LoadConversationPort, SaveConversationPort, SaveMessagePort, LoadMessagesPort,
            MarkReadPort, ListConversationsPort {

        private final Map<ConversationId, Conversation> conversations = new HashMap<>();
        private final List<Message> messages = new ArrayList<>();
        private final Map<String, Instant> lastRead = new HashMap<>();

        /** Si se rellena, el próximo guardado de una conversación directa "pierde la carrera": ya existe otra igual. */
        Conversation competitorWinningTheNextSave;
        int saveAttempts = 0;

        @Override
        public Optional<Conversation> findById(ConversationId id) {
            return Optional.ofNullable(conversations.get(id));
        }

        @Override
        public Optional<Conversation> findByCorrectionId(UUID correctionId) {
            return conversations.values().stream().filter(c -> c.correctionId().equals(correctionId)).findFirst();
        }

        @Override
        public Optional<Conversation> findDirectBetween(UUID one, UUID other) {
            String key = Conversation.directKey(one, other);
            return conversations.values().stream()
                    .filter(c -> c.kind() == ConversationKind.DIRECT)
                    .filter(c -> {
                        var people = c.participants().iterator();
                        return Conversation.directKey(people.next(), people.next()).equals(key);
                    })
                    .findFirst();
        }

        @Override
        public Conversation save(Conversation conversation) {
            saveAttempts++;
            if (competitorWinningTheNextSave != null && conversation.kind() == ConversationKind.DIRECT) {
                Conversation winner = competitorWinningTheNextSave;
                competitorWinningTheNextSave = null;
                conversations.put(winner.id(), winner);
                throw new DirectConversationAlreadyExistsException();
            }
            conversations.put(conversation.id(), conversation);
            return conversation;
        }

        @Override
        public Message save(Message message) {
            messages.add(message);
            return message;
        }

        @Override
        public List<Message> findPage(ConversationId conversationId, MessagePaging paging) {
            List<Message> all = newestFirst(conversationId);
            int start = 0;
            if (paging.before().isPresent()) {
                MessageId cursor = paging.before().get();
                int at = indexOf(all, cursor);
                if (at < 0) {
                    return List.of();   // el cursor no es de esta conversación
                }
                start = at + 1;
            }
            return all.subList(Math.min(start, all.size()), Math.min(start + paging.size(), all.size()));
        }

        @Override
        public void markRead(ConversationId conversationId, UUID userId, Instant at) {
            lastRead.merge(conversationId + "/" + userId, at, (old, now) -> now.isAfter(old) ? now : old);
        }

        @Override
        public List<ConversationSummary> findByParticipant(UUID userId, Paging paging) {
            List<ConversationSummary> all = conversations.values().stream()
                    .filter(c -> c.hasParticipant(userId))
                    .map(c -> new ConversationSummary(c, newestFirst(c.id()).stream().findFirst(), unread(c.id(), userId)))
                    .sorted(Comparator.comparing((ConversationSummary s) ->
                            s.lastMessage().map(Message::createdAt).orElse(s.conversation().createdAt())).reversed())
                    .toList();
            int from = Math.min(paging.offset(), all.size());
            return all.subList(from, Math.min(from + paging.size(), all.size()));
        }

        Instant lastReadOf(ConversationId conversationId, UUID userId) {
            return lastRead.get(conversationId + "/" + userId);
        }

        int storedMessages() {
            return messages.size();
        }

        private int unread(ConversationId conversationId, UUID userId) {
            Instant read = lastRead.get(conversationId + "/" + userId);
            return (int) messages.stream()
                    .filter(m -> m.conversationId().equals(conversationId) && !m.senderId().equals(userId))
                    .filter(m -> read == null || m.createdAt().isAfter(read))
                    .count();
        }

        private List<Message> newestFirst(ConversationId conversationId) {
            return messages.stream().filter(m -> m.conversationId().equals(conversationId))
                    .sorted(Comparator.comparing(Message::createdAt).thenComparing(m -> m.id().value()).reversed()).toList();
        }

        private static int indexOf(List<Message> list, MessageId id) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).id().equals(id)) {
                    return i;
                }
            }
            return -1;
        }
    }
}
