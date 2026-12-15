package com.photographynow.references.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.references.application.Actor;
import com.photographynow.references.application.Paging;
import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.application.port.in.RecreateReferenceUseCase;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Guide;
import com.photographynow.references.domain.GuideAspect;
import com.photographynow.references.domain.PhotoNotAvailableException;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import com.photographynow.references.domain.ReferenceNotFoundException;
import com.photographynow.references.domain.ReferenceStateException;
import com.photographynow.references.domain.ReferenceStatus;
import com.photographynow.references.domain.StaffOnlyException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReferencesServicesTest {

    private final ReferencesTestKit kit = new ReferencesTestKit();
    private final Paging firstPage = Paging.of(0, 20);

    private static final Actor STAFF = new Actor(UUID.randomUUID(), true);
    private static final Actor STUDENT = new Actor(UUID.randomUUID(), false);

    private static Reference.Content content(String title) {
        return new Reference.Content(title, ReferenceKind.FILM, "Una escena", "https://img.test/a.jpg", Difficulty.BEGINNER,
                List.of(new Guide(GuideAspect.LIGHT, "Luz dura lateral"), new Guide(GuideAspect.COLOR, "Verdes fríos")));
    }

    // ------------------------------------------------------------------ catálogo

    @Test
    void the_catalog_shows_only_published_references_filtered_with_my_favorites() {
        Reference film = kit.published("Película", ReferenceKind.FILM, Difficulty.BEGINNER);
        Reference painting = kit.published("Cuadro", ReferenceKind.PAINTING, Difficulty.ADVANCED);
        kit.manage.create(STAFF, content("Borrador"));
        kit.favorites.add(kit.ana, film.id());

        List<ReferenceView> all = kit.browse.list(kit.ana, null, null, firstPage);
        assertThat(all).extracting(v -> v.reference().id()).containsExactlyInAnyOrder(film.id(), painting.id());
        assertThat(all.stream().filter(v -> v.reference().id().equals(film.id())).findFirst().orElseThrow().favorite()).isTrue();
        assertThat(all.stream().filter(v -> v.reference().id().equals(painting.id())).findFirst().orElseThrow().favorite()).isFalse();

        assertThat(kit.browse.list(kit.ana, ReferenceKind.PAINTING, null, firstPage)).extracting(v -> v.reference().id()).containsExactly(painting.id());
        assertThat(kit.browse.list(kit.ana, null, Difficulty.BEGINNER, firstPage)).extracting(v -> v.reference().id()).containsExactly(film.id());
        assertThat(kit.browse.list(kit.luis, ReferenceKind.FILM, null, firstPage).get(0).favorite()).isFalse();
    }

    @Test
    void detail_carries_the_guides_in_order_and_hides_drafts() {
        Reference reference = kit.published("Cine", ReferenceKind.FILM, Difficulty.INTERMEDIATE,
                new Guide(GuideAspect.LENS, "50 mm"), new Guide(GuideAspect.EXPOSURE, "f/2"));
        Reference draft = kit.manage.create(STAFF, content("Borrador"));

        assertThat(kit.browse.get(kit.ana, reference.id()).reference().content().guides()).extracting(Guide::aspect)
                .containsExactly(GuideAspect.LENS, GuideAspect.EXPOSURE);
        assertThatThrownBy(() -> kit.browse.get(kit.ana, draft.id())).isInstanceOf(ReferenceNotFoundException.class);
        assertThatThrownBy(() -> kit.browse.get(kit.ana, UUID.randomUUID())).isInstanceOf(ReferenceNotFoundException.class);
    }

    // ------------------------------------------------------------------ favoritos

    @Test
    void favorites_are_idempotent_and_listed_newest_first() {
        Reference first = kit.published("Uno", ReferenceKind.FILM, Difficulty.BEGINNER);
        Reference second = kit.published("Dos", ReferenceKind.PAINTING, Difficulty.BEGINNER);

        kit.favorites.add(kit.ana, first.id());
        kit.favorites.add(kit.ana, first.id());
        kit.favorites.add(kit.ana, second.id());

        assertThat(kit.favorites.list(kit.ana, firstPage)).extracting(v -> v.reference().id()).containsExactly(second.id(), first.id());
        assertThat(kit.favorites.list(kit.ana, firstPage)).allMatch(ReferenceView::favorite);
        assertThat(kit.favorites.list(kit.luis, firstPage)).isEmpty();

        kit.favorites.remove(kit.ana, first.id());
        kit.favorites.remove(kit.ana, first.id());          // ya no estaba: no pasa nada
        kit.favorites.remove(kit.ana, UUID.randomUUID());   // ni existía
        assertThat(kit.favorites.list(kit.ana, firstPage)).extracting(v -> v.reference().id()).containsExactly(second.id());
    }

    @Test
    void only_published_references_can_be_favorited_and_archived_ones_drop_out_of_the_list() {
        Reference draft = kit.manage.create(STAFF, content("Borrador"));
        Reference published = kit.published("Publicada", ReferenceKind.FILM, Difficulty.BEGINNER);

        assertThatThrownBy(() -> kit.favorites.add(kit.ana, draft.id())).isInstanceOf(ReferenceNotFoundException.class);
        assertThatThrownBy(() -> kit.favorites.add(kit.ana, UUID.randomUUID())).isInstanceOf(ReferenceNotFoundException.class);
        kit.favorites.add(kit.ana, published.id());
        kit.status.archive(STAFF, published.id());

        assertThat(kit.favorites.list(kit.ana, firstPage)).isEmpty();
    }

    // ------------------------------------------------------------------ intentos

    @Test
    void an_attempt_with_my_photo_grants_the_fixed_xp_and_the_cinephile_badge_for_films() {
        Reference film = kit.published("Película", ReferenceKind.FILM, Difficulty.BEGINNER);
        UUID photo = kit.photos.photoOf(kit.ana);

        var result = kit.recreate.recreate(kit.ana, film.id(), photo);

        assertThat(result.xpAwarded()).isEqualTo(RecreateReferenceUseCase.ATTEMPT_XP).isEqualTo(50);
        assertThat(kit.rewards.xpCalls).containsExactly(new ReferencesTestKit.RecordingRewards.XpCall(kit.ana, result.attempt().id(), 50));
        assertThat(kit.rewards.badges).containsExactly("CINEPHILE");
        assertThat(kit.rewards.activity).containsExactly(kit.ana);
        assertThat(kit.store.attempts).hasSize(1);
    }

    @Test
    void non_film_references_grant_xp_but_no_badge_and_each_attempt_has_its_own_xp_source() {
        Reference painting = kit.published("Cuadro", ReferenceKind.PAINTING, Difficulty.BEGINNER);

        var first = kit.recreate.recreate(kit.ana, painting.id(), kit.photos.photoOf(kit.ana));
        var second = kit.recreate.recreate(kit.ana, painting.id(), kit.photos.photoOf(kit.ana));

        assertThat(kit.rewards.badges).isEmpty();
        assertThat(kit.rewards.xpCalls).extracting(c -> c.attemptId()).containsExactly(first.attempt().id(), second.attempt().id());
    }

    @Test
    void someone_elses_deleted_or_missing_photos_are_rejected_and_nothing_is_stored() {
        Reference film = kit.published("Película", ReferenceKind.FILM, Difficulty.BEGINNER);
        UUID others = kit.photos.photoOf(kit.luis);
        UUID deleted = kit.photos.photoOf(kit.ana);
        kit.photos.deleted.add(deleted);

        for (UUID photo : List.of(others, deleted, UUID.randomUUID())) {
            assertThatThrownBy(() -> kit.recreate.recreate(kit.ana, film.id(), photo)).isInstanceOf(PhotoNotAvailableException.class);
        }
        assertThat(kit.store.attempts).isEmpty();
        assertThat(kit.rewards.xpCalls).isEmpty();
    }

    @Test
    void attempting_a_draft_or_unknown_reference_is_not_found() {
        Reference draft = kit.manage.create(STAFF, content("Borrador"));
        UUID photo = kit.photos.photoOf(kit.ana);

        assertThatThrownBy(() -> kit.recreate.recreate(kit.ana, draft.id(), photo)).isInstanceOf(ReferenceNotFoundException.class);
        assertThatThrownBy(() -> kit.recreate.recreate(kit.ana, UUID.randomUUID(), photo)).isInstanceOf(ReferenceNotFoundException.class);
    }

    @Test
    void my_attempts_carry_a_link_to_the_photo_or_none_if_it_is_gone() {
        Reference film = kit.published("Película", ReferenceKind.FILM, Difficulty.BEGINNER);
        UUID photo = kit.photos.photoOf(kit.ana);
        kit.recreate.recreate(kit.ana, film.id(), photo);

        var views = kit.listMine.list(kit.ana, firstPage);
        assertThat(views).hasSize(1);
        assertThat(views.get(0).referenceTitle()).isEqualTo("Película");
        assertThat(views.get(0).photo().url()).isEqualTo("https://files.test/" + photo);

        kit.photos.deleted.add(photo);
        assertThat(kit.listMine.list(kit.ana, firstPage).get(0).photo()).isNull();
        assertThat(kit.listMine.list(kit.luis, firstPage)).isEmpty();
    }

    // ------------------------------------------------------------------ gestión

    @Test
    void management_is_for_staff_only() {
        assertThatThrownBy(() -> kit.manage.create(STUDENT, content("X"))).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.manage.listAll(STUDENT, firstPage)).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.manage.update(STUDENT, UUID.randomUUID(), content("X"))).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.status.publish(STUDENT, UUID.randomUUID())).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.status.archive(STUDENT, UUID.randomUUID())).isInstanceOf(StaffOnlyException.class);
    }

    @Test
    void create_publish_archive_follow_the_lifecycle() {
        Reference created = kit.manage.create(STAFF, content("Ciclo"));
        assertThat(created.status()).isEqualTo(ReferenceStatus.DRAFT);

        kit.status.publish(STAFF, created.id());
        assertThat(kit.store.references.get(created.id()).status()).isEqualTo(ReferenceStatus.PUBLISHED);
        assertThatThrownBy(() -> kit.status.publish(STAFF, created.id())).isInstanceOf(ReferenceStateException.class);

        kit.status.archive(STAFF, created.id());
        assertThat(kit.store.references.get(created.id()).status()).isEqualTo(ReferenceStatus.ARCHIVED);
        assertThatThrownBy(() -> kit.status.archive(STAFF, created.id())).isInstanceOf(ReferenceStateException.class);
        assertThatThrownBy(() -> kit.status.publish(STAFF, created.id())).isInstanceOf(ReferenceStateException.class);
        assertThatThrownBy(() -> kit.status.publish(STAFF, UUID.randomUUID())).isInstanceOf(ReferenceNotFoundException.class);
    }

    @Test
    void update_replaces_content_and_guides_but_keeps_state() {
        Reference created = kit.manage.create(STAFF, content("Antes"));
        kit.status.publish(STAFF, created.id());

        Reference updated = kit.manage.update(STAFF, created.id(), new Reference.Content("Después", ReferenceKind.PAINTING, null,
                "https://img.test/b.jpg", Difficulty.ADVANCED, List.of(new Guide(GuideAspect.COMPOSITION, "Regla de tercios"))));

        assertThat(updated.content().title()).isEqualTo("Después");
        assertThat(updated.status()).isEqualTo(ReferenceStatus.PUBLISHED);
        assertThat(kit.store.references.get(created.id()).content().guides()).extracting(Guide::aspect).containsExactly(GuideAspect.COMPOSITION);
        assertThatThrownBy(() -> kit.manage.update(STAFF, UUID.randomUUID(), content("X"))).isInstanceOf(ReferenceNotFoundException.class);
    }
}
