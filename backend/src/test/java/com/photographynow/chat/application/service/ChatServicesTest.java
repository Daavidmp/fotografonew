package com.photographynow.chat.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.Paging;
import com.photographynow.chat.application.port.in.OpenCorrectionConversationUseCase.Command;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationNotFoundException;
import com.photographynow.chat.domain.InvalidConversationException;
import com.photographynow.chat.domain.InvalidMessageException;
import com.photographynow.chat.domain.Message;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatServicesTest {

    private final ChatTestKit kit = new ChatTestKit();
    private ConversationId conversation;

    @BeforeEach
    void aConversationExists() {
        conversation = kit.conversationOfAnaAndAngel();
    }

    // ------------------------------------------------------------------ abrir

    @Test
    void opening_creates_a_conversation_between_the_student_and_the_corrector() {
        Conversation stored = kit.chat.findById(conversation).orElseThrow();

        assertThat(stored.participants()).containsExactlyInAnyOrder(kit.ana, kit.angel);
        assertThat(stored.createdAt()).isEqualTo(ChatTestKit.START);
    }

    @Test
    void opening_twice_for_the_same_correction_returns_the_same_conversation() {
        UUID correction = UUID.randomUUID();

        ConversationId first = kit.open.open(new Command(correction, kit.ana, kit.angel));
        ConversationId second = kit.open.open(new Command(correction, kit.ana, kit.angel));

        assertThat(second).isEqualTo(first);
    }

    @Test
    void a_conversation_needs_two_different_people() {
        assertThatThrownBy(() -> kit.open.open(new Command(UUID.randomUUID(), kit.ana, kit.ana)))
                .isInstanceOf(InvalidConversationException.class);
    }

    @Test
    void a_participant_finds_it_by_correction_and_a_stranger_does_not() {
        UUID correction = kit.chat.findById(conversation).orElseThrow().correctionId();

        assertThat(kit.find.find(kit.ana, correction).id()).isEqualTo(conversation);
        assertThat(kit.find.find(kit.angel, correction).id()).isEqualTo(conversation);
        assertThatThrownBy(() -> kit.find.find(kit.luis, correction)).isInstanceOf(ConversationNotFoundException.class);
        assertThatThrownBy(() -> kit.find.find(kit.ana, UUID.randomUUID())).isInstanceOf(ConversationNotFoundException.class);
    }

    // ------------------------------------------------------------------ enviar

    @Test
    void a_participant_sends_a_message_and_it_is_stored() {
        Message message = kit.send.send(kit.ana, conversation, "  ¿Encuadre? ¿Qué es eso?  ");

        assertThat(message.body()).isEqualTo("¿Encuadre? ¿Qué es eso?");
        assertThat(message.senderId()).isEqualTo(kit.ana);
        assertThat(message.createdAt()).isEqualTo(ChatTestKit.START);
        assertThat(kit.chat.storedMessages()).isEqualTo(1);
    }

    @Test
    void writing_counts_as_having_read_up_to_that_moment() {
        Message message = kit.send.send(kit.ana, conversation, "hola");

        assertThat(kit.chat.lastReadOf(conversation, kit.ana)).isEqualTo(message.createdAt());
        assertThat(kit.chat.lastReadOf(conversation, kit.angel)).isNull();
    }

    @Test
    void a_stranger_cannot_write_and_is_told_the_conversation_does_not_exist() {
        assertThatThrownBy(() -> kit.send.send(kit.luis, conversation, "hola")).isInstanceOf(ConversationNotFoundException.class);
        assertThatThrownBy(() -> kit.send.send(kit.ana, ConversationId.generate(), "hola")).isInstanceOf(ConversationNotFoundException.class);
        assertThat(kit.chat.storedMessages()).isZero();
    }

    @Test
    void invalid_messages_store_nothing() {
        assertThatThrownBy(() -> kit.send.send(kit.ana, conversation, "   ")).isInstanceOf(InvalidMessageException.class);
        assertThatThrownBy(() -> kit.send.send(kit.ana, conversation, "x".repeat(2001))).isInstanceOf(InvalidMessageException.class);
        assertThat(kit.chat.storedMessages()).isZero();
        assertThat(kit.events.sent).isEmpty();   // lo que no se guarda no se avisa
    }

    @Test
    void a_sent_message_is_announced_in_real_time_to_both_participants_and_only_them() {
        Message message = kit.send.send(kit.ana, conversation, "hola");

        assertThat(kit.events.sent).singleElement().satisfies(event -> {
            assertThat(event.recipients()).containsExactlyInAnyOrder(kit.ana, kit.angel);   // Ana también: puede tener otro dispositivo abierto
            assertThat(event.message().message().id()).isEqualTo(message.id());
        });
    }

    @Test
    void only_the_other_person_gets_a_bandeja_notification_never_the_sender() {
        kit.send.send(kit.ana, conversation, "hola");

        assertThat(kit.notifications.sent).singleElement().satisfies(n -> {
            assertThat(n.recipient()).isEqualTo(kit.angel);
            assertThat(n.sender()).isEqualTo(kit.ana);
            assertThat(n.photo()).isFalse();
        });
    }

    // ------------------------------------------------------------------ leer

    @Test
    void messages_come_newest_first_and_only_for_participants() {
        Message first = kit.say(kit.ana, conversation, "uno");
        Message second = kit.say(kit.angel, conversation, "dos");
        Message third = kit.say(kit.ana, conversation, "tres");

        List<MessageView> read = kit.listMessages.list(kit.angel, conversation, MessagePaging.of(null, null));

        assertThat(read).extracting(view -> view.message().id()).containsExactly(third.id(), second.id(), first.id());
        assertThatThrownBy(() -> kit.listMessages.list(kit.luis, conversation, MessagePaging.of(null, null)))
                .isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void the_cursor_goes_back_page_by_page_without_repeating_or_skipping() {
        List<Message> sent = new java.util.ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            sent.add(kit.say(i % 2 == 0 ? kit.angel : kit.ana, conversation, "mensaje " + i));
        }

        List<MessageView> page1 = kit.listMessages.list(kit.ana, conversation, MessagePaging.of(null, 2));
        List<MessageView> page2 = kit.listMessages.list(kit.ana, conversation, MessagePaging.of(page1.getLast().message().id(), 2));
        List<MessageView> page3 = kit.listMessages.list(kit.ana, conversation, MessagePaging.of(page2.getLast().message().id(), 2));
        List<MessageView> page4 = kit.listMessages.list(kit.ana, conversation, MessagePaging.of(page3.getLast().message().id(), 2));

        assertThat(page1).extracting(view -> view.message().body()).containsExactly("mensaje 5", "mensaje 4");
        assertThat(page2).extracting(view -> view.message().body()).containsExactly("mensaje 3", "mensaje 2");
        assertThat(page3).extracting(view -> view.message().body()).containsExactly("mensaje 1");
        assertThat(page4).isEmpty();
    }

    @Test
    void a_cursor_from_another_conversation_returns_nothing() {
        ConversationId other = kit.open.open(new Command(UUID.randomUUID(), kit.luis, kit.angel));
        Message foreign = kit.say(kit.luis, other, "secreto");
        kit.say(kit.ana, conversation, "mío");

        assertThat(kit.listMessages.list(kit.ana, conversation, MessagePaging.of(foreign.id(), 10))).isEmpty();   // ni una pista de lo de la otra
    }

    @Test
    void the_page_size_is_capped() {
        assertThat(MessagePaging.of(null, 100_000).size()).isEqualTo(MessagePaging.MAX_SIZE);
        assertThat(MessagePaging.of(null, 0).size()).isEqualTo(MessagePaging.DEFAULT_SIZE);
        assertThat(MessagePaging.of(null, null).size()).isEqualTo(MessagePaging.DEFAULT_SIZE);
    }

    // ------------------------------------------------------------------ no leídos y lista de chats

    @Test
    void messages_from_the_other_person_count_as_unread_until_read() {
        kit.say(kit.ana, conversation, "Esta foto no vale nada…");
        kit.say(kit.angel, conversation, "Mueve el encuadre a la derecha");
        kit.say(kit.angel, conversation, "Te paso una clase");

        assertThat(unreadFor(kit.ana)).isEqualTo(2);     // lo de Ángel
        assertThat(unreadFor(kit.angel)).isEqualTo(0);   // Ángel contestó después del mensaje de Ana: ya está al día

        kit.markRead.markRead(kit.ana, conversation);

        assertThat(unreadFor(kit.ana)).isZero();
    }

    @Test
    void your_own_messages_are_never_unread_for_you() {
        kit.say(kit.ana, conversation, "uno");
        kit.say(kit.ana, conversation, "dos");

        assertThat(unreadFor(kit.ana)).isZero();
        assertThat(unreadFor(kit.angel)).isEqualTo(2);
    }

    @Test
    void reading_never_moves_backwards() {
        kit.say(kit.ana, conversation, "uno");
        kit.say(kit.angel, conversation, "dos");
        kit.markRead.markRead(kit.ana, conversation);
        var readAt = kit.chat.lastReadOf(conversation, kit.ana);

        kit.chat.markRead(conversation, kit.ana, readAt.minus(Duration.ofHours(1)));   // una petición vieja llega tarde

        assertThat(kit.chat.lastReadOf(conversation, kit.ana)).isEqualTo(readAt);
    }

    @Test
    void only_participants_can_mark_a_conversation_as_read() {
        assertThatThrownBy(() -> kit.markRead.markRead(kit.luis, conversation)).isInstanceOf(ConversationNotFoundException.class);
        assertThatThrownBy(() -> kit.markRead.markRead(kit.ana, ConversationId.generate())).isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void the_chat_list_shows_my_conversations_with_the_last_message_most_recent_first() {
        ConversationId older = conversation;
        kit.say(kit.ana, older, "primera conversación");
        ConversationId newer = kit.open.open(new Command(UUID.randomUUID(), kit.ana, kit.luis));
        kit.say(kit.luis, newer, "segunda conversación");
        kit.open.open(new Command(UUID.randomUUID(), kit.luis, kit.angel));   // de otras personas: no sale

        List<ConversationSummary> mine = kit.listMine.list(kit.ana, Paging.of(0, 10));

        assertThat(mine).extracting(s -> s.conversation().id()).containsExactly(newer, older);
        assertThat(mine.getFirst().lastMessage().orElseThrow().body()).isEqualTo("segunda conversación");
        assertThat(mine.getFirst().unread()).isEqualTo(1);
    }

    @Test
    void a_conversation_without_messages_still_appears_in_the_list() {
        List<ConversationSummary> mine = kit.listMine.list(kit.angel, Paging.of(0, 10));

        assertThat(mine).singleElement().satisfies(s -> {
            assertThat(s.lastMessage()).isEmpty();
            assertThat(s.unread()).isZero();
        });
    }

    private int unreadFor(UUID user) {
        return kit.listMine.list(user, Paging.of(0, 10)).getFirst().unread();
    }
}
