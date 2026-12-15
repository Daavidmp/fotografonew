package com.photographynow.challenges.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChallengeDomainTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private static Challenge.Content content(int minLevel, int xp, String thumbnail, Tip... tips) {
        return new Challenge.Content("Retrato", "Un retrato", ChallengeCategory.PORTRAIT, minLevel, xp, 10, thumbnail, null, List.of(tips));
    }

    @Test
    void a_new_challenge_is_a_draft_and_lockedness_depends_on_the_level() {
        Challenge challenge = Challenge.create(content(3, 20, null), NOW);

        assertThat(challenge.status()).isEqualTo(ChallengeStatus.DRAFT);
        assertThat(challenge.isPublished()).isFalse();
        assertThat(challenge.isLockedFor(2)).isTrue();
        assertThat(challenge.isLockedFor(3)).isFalse();
    }

    @Test
    void only_a_tip_on_the_light_topic_makes_it_a_light_challenge() {
        assertThat(Challenge.create(content(1, 0, null, new Tip("LIGHT", "Luz", "Ventana")), NOW).hasLightTip()).isTrue();
        assertThat(Challenge.create(content(1, 0, null, new Tip("ISO", "ISO", "Bájalo"), new Tip(null, "Hola", "x")), NOW).hasLightTip()).isFalse();
    }

    @Test
    void invalid_content_is_rejected() {
        assertThatThrownBy(() -> content(0, 10, null)).isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> content(1, -1, null)).isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> content(1, 10, "http://inseguro.test/a.jpg")).isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> content(1, 10, "https://x.test/" + "a".repeat(500))).isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> new Challenge.Content("  ", "d", ChallengeCategory.FREE, 1, 1, null, null, null, null))
                .isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> new Challenge.Content("t", "d", null, 1, 1, null, null, null, null))
                .isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> new Challenge.Content("t", "d", ChallengeCategory.FREE, 1, 1, 0, null, null, null))
                .isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> new Tip("LIGHT", "", "cuerpo")).isInstanceOf(InvalidChallengeException.class);
        assertThatThrownBy(() -> new Tip("LIGHT", "t", " ")).isInstanceOf(InvalidChallengeException.class);
    }

    @Test
    void editing_keeps_identity_status_and_creation_date() {
        Challenge original = Challenge.create(content(1, 5, null), NOW);
        Challenge edited = original.edit(content(2, 8, "https://img.test/a.jpg"), NOW.plusSeconds(60));

        assertThat(edited.id()).isEqualTo(original.id());
        assertThat(edited.createdAt()).isEqualTo(NOW);
        assertThat(edited.updatedAt()).isEqualTo(NOW.plusSeconds(60));
        assertThat(edited.minLevel()).isEqualTo(2);
    }
}
