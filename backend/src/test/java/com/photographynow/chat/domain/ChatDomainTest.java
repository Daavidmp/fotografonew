package com.photographynow.chat.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChatDomainTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00.123456789Z");
    private final UUID ana = UUID.randomUUID();
    private final UUID angel = UUID.randomUUID();
    private final UUID correction = UUID.randomUUID();

    // ------------------------------------------------------------------ mensajes

    @Test
    void a_message_is_trimmed_and_keeps_who_wrote_it() {
        ConversationId conversation = ConversationId.generate();

        Message message = Message.write(conversation, ana, "  ¿Encuadre? ¿Qué es eso?  ", NOW);

        assertThat(message.body()).isEqualTo("¿Encuadre? ¿Qué es eso?");
        assertThat(message.senderId()).isEqualTo(ana);
        assertThat(message.conversationId()).isEqualTo(conversation);
    }

    @Test
    void the_time_is_cut_to_microseconds_because_that_is_what_the_database_keeps() {
        Message message = Message.write(ConversationId.generate(), ana, "hola", NOW);

        assertThat(message.createdAt()).isEqualTo(Instant.parse("2026-12-15T10:00:00.123456Z"));
    }

    @Test
    void empty_or_blank_messages_are_rejected() {
        ConversationId c = ConversationId.generate();

        assertThatThrownBy(() -> Message.write(c, ana, null, NOW)).isInstanceOf(InvalidMessageException.class);
        assertThatThrownBy(() -> Message.write(c, ana, "", NOW)).isInstanceOf(InvalidMessageException.class);
        assertThatThrownBy(() -> Message.write(c, ana, "  \n\t ", NOW)).isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void a_message_can_have_up_to_2000_characters() {
        ConversationId c = ConversationId.generate();

        assertThatCode(() -> Message.write(c, ana, "x".repeat(2000), NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Message.write(c, ana, "x".repeat(2001), NOW)).isInstanceOf(InvalidMessageException.class);
    }

    // ------------------------------------------------------------------ emojis

    @Test
    void emojis_are_kept_intact_including_skin_tones_families_and_flags() {
        ConversationId c = ConversationId.generate();
        String text = "Gracias 👍🏽 por la ayuda 👨‍👩‍👧‍👦 desde 🇪🇸 ❤️";

        assertThat(Message.write(c, ana, text, NOW).body()).isEqualTo(text);
    }

    @Test
    void the_length_limit_counts_real_characters_so_an_emoji_counts_as_one_not_two() {
        ConversationId c = ConversationId.generate();
        String twoThousandEmojis = "😀".repeat(2000);   // cada 😀 ocupa 2 unidades en Java, pero es 1 carácter para quien escribe

        assertThat(twoThousandEmojis.length()).isEqualTo(4000);
        assertThatCode(() -> Message.write(c, ana, twoThousandEmojis, NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Message.write(c, ana, "😀".repeat(2001), NOW)).isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void a_message_that_is_only_emojis_is_a_valid_message() {
        assertThat(Message.write(ConversationId.generate(), ana, "👍", NOW).body()).isEqualTo("👍");
    }

    // ------------------------------------------------------------------ fotos adjuntas

    @Test
    void a_photo_message_carries_the_photo_and_an_optional_caption() {
        ConversationId c = ConversationId.generate();
        UUID photo = UUID.randomUUID();

        Message withCaption = Message.attachPhoto(c, ana, photo, "  Así me queda el encuadre  ", NOW);
        Message withoutCaption = Message.attachPhoto(c, ana, photo, null, NOW);
        Message blankCaption = Message.attachPhoto(c, ana, photo, "   ", NOW);

        assertThat(withCaption.kind()).isEqualTo(MessageKind.IMAGE);
        assertThat(withCaption.photoId()).isEqualTo(photo);
        assertThat(withCaption.body()).isEqualTo("Así me queda el encuadre");
        assertThat(withoutCaption.body()).isNull();
        assertThat(blankCaption.body()).isNull();
    }

    @Test
    void a_photo_message_needs_a_photo_and_a_caption_follows_the_text_rules() {
        ConversationId c = ConversationId.generate();

        assertThatThrownBy(() -> Message.attachPhoto(c, ana, null, "sin foto", NOW)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Message.attachPhoto(c, ana, UUID.randomUUID(), "x".repeat(2001), NOW)).isInstanceOf(InvalidMessageException.class);
    }

    @Test
    void a_text_message_has_no_photo() {
        Message text = Message.write(ConversationId.generate(), ana, "hola", NOW);

        assertThat(text.kind()).isEqualTo(MessageKind.TEXT);
        assertThat(text.photoId()).isNull();
    }

    @Test
    void each_message_gets_its_own_id() {
        ConversationId c = ConversationId.generate();

        assertThat(Message.write(c, ana, "a", NOW).id()).isNotEqualTo(Message.write(c, ana, "a", NOW).id());
    }

    // ------------------------------------------------------------------ conversaciones

    @Test
    void a_correction_conversation_has_the_student_and_the_corrector() {
        Conversation conversation = Conversation.openForCorrection(correction, ana, angel, NOW);

        assertThat(conversation.correctionId()).isEqualTo(correction);
        assertThat(conversation.participants()).containsExactlyInAnyOrder(ana, angel);
        assertThat(conversation.hasParticipant(ana)).isTrue();
        assertThat(conversation.hasParticipant(UUID.randomUUID())).isFalse();
    }

    @Test
    void a_correction_conversation_knows_its_kind() {
        Conversation conversation = Conversation.openForCorrection(correction, ana, angel, NOW);

        assertThat(conversation.kind()).isEqualTo(ConversationKind.CORRECTION);
    }

    @Test
    void a_direct_conversation_has_no_correction() {
        Conversation conversation = Conversation.openDirect(ana, angel, NOW);

        assertThat(conversation.kind()).isEqualTo(ConversationKind.DIRECT);
        assertThat(conversation.correctionId()).isNull();
        assertThat(conversation.participants()).containsExactlyInAnyOrder(ana, angel);
    }

    @Test
    void a_direct_conversation_needs_two_different_people() {
        assertThatThrownBy(() -> Conversation.openDirect(ana, ana, NOW)).isInstanceOf(InvalidConversationException.class);
    }

    @Test
    void the_pair_key_is_the_same_whatever_the_order() {
        assertThat(Conversation.directKey(ana, angel)).isEqualTo(Conversation.directKey(angel, ana));
        assertThat(Conversation.directKey(ana, angel)).isNotEqualTo(Conversation.directKey(ana, UUID.randomUUID()));
        assertThat(Conversation.directKey(ana, angel)).hasSize(73).contains(":");   // cabe en la columna direct_key varchar(73)
    }

    @Test
    void it_needs_two_different_people() {
        assertThatThrownBy(() -> Conversation.openForCorrection(correction, ana, ana, NOW)).isInstanceOf(InvalidConversationException.class);
    }

    @Test
    void a_stranger_is_told_it_does_not_exist() {
        Conversation conversation = Conversation.openForCorrection(correction, ana, angel, NOW);

        assertThatCode(() -> conversation.requireParticipant(angel)).doesNotThrowAnyException();
        assertThatThrownBy(() -> conversation.requireParticipant(UUID.randomUUID())).isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void participants_cannot_be_changed_from_outside() {
        Conversation conversation = Conversation.openForCorrection(correction, ana, angel, NOW);

        assertThatThrownBy(() -> conversation.participants().add(UUID.randomUUID())).isInstanceOf(UnsupportedOperationException.class);
    }
}
