package com.photographynow.chat.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.domain.AttachmentNotAvailableException;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationNotFoundException;
import com.photographynow.chat.domain.InvalidMessageException;
import com.photographynow.chat.domain.MessageKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SendPhotoMessageServiceTest {

    private final ChatTestKit kit = new ChatTestKit();
    private ConversationId conversation;

    @BeforeEach
    void aConversationExists() {
        conversation = kit.conversationOfAnaAndAngel();
    }

    @Test
    void a_participant_sends_one_of_her_own_photos_with_a_caption() {
        UUID screenshot = kit.photos.newPhotoOf(kit.ana);

        MessageView sent = kit.sendPhoto.send(kit.ana, conversation, screenshot, "Mira, así me sale en pantalla");

        assertThat(sent.message().kind()).isEqualTo(MessageKind.IMAGE);
        assertThat(sent.message().photoId()).isEqualTo(screenshot);
        assertThat(sent.message().body()).isEqualTo("Mira, así me sale en pantalla");
        assertThat(sent.photo()).isPresent();
        assertThat(kit.chat.storedMessages()).isEqualTo(1);
    }

    @Test
    void both_participants_are_notified_in_real_time_with_the_photo_link() {
        UUID screenshot = kit.photos.newPhotoOf(kit.ana);

        kit.sendPhoto.send(kit.ana, conversation, screenshot, "captura");

        assertThat(kit.events.sent).singleElement().satisfies(event -> {
            assertThat(event.recipients()).containsExactlyInAnyOrder(kit.ana, kit.angel);
            assertThat(event.message().photo()).isPresent();
        });
    }

    @Test
    void a_rejected_photo_notifies_nobody() {
        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, UUID.randomUUID(), null))
                .isInstanceOf(AttachmentNotAvailableException.class);

        assertThat(kit.events.sent).isEmpty();
    }

    @Test
    void the_caption_is_optional() {
        MessageView sent = kit.sendPhoto.send(kit.ana, conversation, kit.photos.newPhotoOf(kit.ana), null);

        assertThat(sent.message().body()).isNull();
    }

    @Test
    void the_other_person_reads_it_with_a_temporary_link_to_the_photo() {
        UUID screenshot = kit.photos.newPhotoOf(kit.ana);
        kit.sendPhoto.send(kit.ana, conversation, screenshot, "captura");

        List<MessageView> read = kit.listMessages.list(kit.angel, conversation, MessagePaging.of(null, null));

        assertThat(read).singleElement().satisfies(view -> {
            assertThat(view.message().kind()).isEqualTo(MessageKind.IMAGE);
            assertThat(view.photo()).hasValueSatisfying(link -> assertThat(link.url()).contains(screenshot.toString()));
        });
    }

    @Test
    void text_messages_come_without_a_link() {
        kit.send.send(kit.ana, conversation, "hola");

        assertThat(kit.listMessages.list(kit.angel, conversation, MessagePaging.of(null, null)))
                .singleElement().satisfies(view -> assertThat(view.photo()).isEmpty());
    }

    @Test
    void you_cannot_send_someone_elses_photo_not_even_the_other_persons() {
        UUID angelsPhoto = kit.photos.newPhotoOf(kit.angel);
        UUID lusPhoto = kit.photos.newPhotoOf(kit.luis);

        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, angelsPhoto, null)).isInstanceOf(AttachmentNotAvailableException.class);
        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, lusPhoto, null)).isInstanceOf(AttachmentNotAvailableException.class);
        assertThat(kit.chat.storedMessages()).isZero();
    }

    @Test
    void an_unknown_or_deleted_photo_is_rejected_the_same_way() {
        UUID deleted = kit.photos.newPhotoOf(kit.ana);
        kit.photos.delete(deleted);

        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, UUID.randomUUID(), null)).isInstanceOf(AttachmentNotAvailableException.class);
        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, deleted, null)).isInstanceOf(AttachmentNotAvailableException.class);
    }

    @Test
    void a_stranger_cannot_send_photos_to_a_conversation_and_gets_not_found() {
        UUID lusPhoto = kit.photos.newPhotoOf(kit.luis);

        assertThatThrownBy(() -> kit.sendPhoto.send(kit.luis, conversation, lusPhoto, null)).isInstanceOf(ConversationNotFoundException.class);
        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, ConversationId.generate(), kit.photos.newPhotoOf(kit.ana), null))
                .isInstanceOf(ConversationNotFoundException.class);
    }

    @Test
    void a_too_long_caption_stores_nothing() {
        UUID photo = kit.photos.newPhotoOf(kit.ana);

        assertThatThrownBy(() -> kit.sendPhoto.send(kit.ana, conversation, photo, "x".repeat(2001))).isInstanceOf(InvalidMessageException.class);
        assertThat(kit.chat.storedMessages()).isZero();
    }

    @Test
    void if_the_sender_deletes_the_photo_later_the_message_stays_but_without_the_picture() {
        UUID screenshot = kit.photos.newPhotoOf(kit.ana);
        kit.sendPhoto.send(kit.ana, conversation, screenshot, "captura");

        kit.photos.delete(screenshot);

        assertThat(kit.listMessages.list(kit.angel, conversation, MessagePaging.of(null, null)))
                .singleElement().satisfies(view -> {
                    assertThat(view.message().body()).isEqualTo("captura");
                    assertThat(view.photo()).isEmpty();
                });
    }

    @Test
    void sending_a_photo_counts_as_having_read_up_to_that_moment() {
        MessageView sent = kit.sendPhoto.send(kit.ana, conversation, kit.photos.newPhotoOf(kit.ana), null);

        assertThat(kit.chat.lastReadOf(conversation, kit.ana)).isEqualTo(sent.message().createdAt());
    }
}
