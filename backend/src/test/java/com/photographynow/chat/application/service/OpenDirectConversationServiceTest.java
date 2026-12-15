package com.photographynow.chat.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.chat.application.Paging;
import com.photographynow.chat.domain.ChatNotAllowedException;
import com.photographynow.chat.domain.ChatPartnerNotFoundException;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationKind;
import com.photographynow.chat.domain.InvalidConversationException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OpenDirectConversationServiceTest {

    private final ChatTestKit kit = new ChatTestKit();

    @Test
    void a_student_opens_a_chat_with_a_corrector_without_any_correction() {
        Conversation chat = kit.openDirect.open(kit.ana, kit.angel);

        assertThat(chat.kind()).isEqualTo(ConversationKind.DIRECT);
        assertThat(chat.correctionId()).isNull();
        assertThat(chat.participants()).containsExactlyInAnyOrder(kit.ana, kit.angel);
        assertThat(chat.createdAt()).isEqualTo(ChatTestKit.START);
    }

    @Test
    void the_chat_is_usable_straight_away_by_both_people() {
        Conversation chat = kit.openDirect.open(kit.ana, kit.angel);

        kit.send.send(kit.ana, chat.id(), "Hola, ¿podrías ayudarme con el encuadre?");
        kit.send.send(kit.angel, chat.id(), "¡Claro!");

        assertThat(kit.listMine.list(kit.ana, Paging.of(0, 10))).singleElement()
                .satisfies(s -> assertThat(s.conversation().kind()).isEqualTo(ConversationKind.DIRECT));
    }

    @Test
    void opening_it_again_gives_the_same_chat_whoever_opens_it() {
        Conversation first = kit.openDirect.open(kit.ana, kit.angel);

        Conversation again = kit.openDirect.open(kit.ana, kit.angel);
        Conversation fromTheOtherSide = kit.openDirect.open(kit.angel, kit.ana);

        assertThat(again.id()).isEqualTo(first.id());
        assertThat(fromTheOtherSide.id()).isEqualTo(first.id());
        assertThat(kit.chat.saveAttempts).isEqualTo(1);
    }

    @Test
    void a_chat_with_a_corrector_is_separate_from_the_chat_of_a_correction() {
        UUID correction = UUID.randomUUID();
        var correctionChat = kit.open.open(new com.photographynow.chat.application.port.in.OpenCorrectionConversationUseCase.Command(
                correction, kit.ana, kit.angel));

        Conversation direct = kit.openDirect.open(kit.ana, kit.angel);

        assertThat(direct.id()).isNotEqualTo(correctionChat);
        assertThat(kit.listMine.list(kit.ana, Paging.of(0, 10))).hasSize(2);
    }

    @Test
    void two_students_cannot_open_a_chat_between_them() {
        assertThatThrownBy(() -> kit.openDirect.open(kit.ana, kit.luis)).isInstanceOf(ChatNotAllowedException.class);
        assertThat(kit.chat.saveAttempts).isZero();
    }

    @Test
    void a_corrector_can_write_to_a_student_first() {
        assertThat(kit.openDirect.open(kit.angel, kit.ana).participants()).containsExactlyInAnyOrder(kit.ana, kit.angel);
    }

    @Test
    void two_staff_members_can_chat() {
        UUID marta = UUID.randomUUID();
        kit.directory.add(marta, true, true);

        assertThat(kit.openDirect.open(kit.angel, marta).participants()).containsExactlyInAnyOrder(kit.angel, marta);
    }

    @Test
    void nobody_can_open_a_chat_with_themselves() {
        assertThatThrownBy(() -> kit.openDirect.open(kit.ana, kit.ana)).isInstanceOf(InvalidConversationException.class);
    }

    @Test
    void the_other_person_must_exist_and_be_active() {
        UUID suspended = UUID.randomUUID();
        kit.directory.add(suspended, true, false);

        assertThatThrownBy(() -> kit.openDirect.open(kit.ana, UUID.randomUUID())).isInstanceOf(ChatPartnerNotFoundException.class);
        assertThatThrownBy(() -> kit.openDirect.open(kit.ana, suspended)).isInstanceOf(ChatPartnerNotFoundException.class);
        assertThat(kit.chat.saveAttempts).isZero();
    }

    @Test
    void someone_whose_own_account_is_not_active_cannot_open_chats() {
        UUID banned = UUID.randomUUID();
        kit.directory.add(banned, false, false);

        assertThatThrownBy(() -> kit.openDirect.open(banned, kit.angel)).isInstanceOf(ChatNotAllowedException.class);
    }

    @Test
    void an_existing_chat_is_still_returned_if_the_corrector_is_no_longer_active() {
        Conversation chat = kit.openDirect.open(kit.ana, kit.angel);
        kit.directory.add(kit.angel, true, false);   // suspendido después

        assertThat(kit.openDirect.open(kit.ana, kit.angel).id()).isEqualTo(chat.id());
    }

    @Test
    void when_two_people_open_it_at_the_same_time_the_loser_gets_the_winners_chat() {
        // Mientras guardamos el nuestro, la otra persona ya ha abierto el chat entre las mismas dos.
        Conversation winner = Conversation.openDirect(kit.angel, kit.ana, ChatTestKit.START);
        kit.chat.competitorWinningTheNextSave = winner;

        Conversation result = kit.openDirect.open(kit.ana, kit.angel);

        assertThat(result.id()).isEqualTo(winner.id());
        assertThat(kit.listMine.list(kit.ana, Paging.of(0, 10))).hasSize(1);   // un solo chat, no dos
    }
}
