package com.photographynow.lessons.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.LessonProgress;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonLockedException;
import com.photographynow.lessons.domain.LessonNotEditableException;
import com.photographynow.lessons.domain.LessonNotFoundException;
import com.photographynow.lessons.domain.LessonStatus;
import com.photographynow.lessons.domain.NotAllowedToManageException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LessonsServicesTest {

    private final LessonsTestKit kit = new LessonsTestKit();
    private final Actor author = new Actor(kit.instructor, true, false);
    private final Actor stranger = new Actor(UUID.randomUUID(), true, false);
    private final Actor admin = new Actor(UUID.randomUUID(), false, true);
    private final Actor studentActor = new Actor(kit.student, false, false);

    // ------------------------------------------------------------------ gestión

    @Test
    void an_instructor_creates_a_draft() {
        Lesson lesson = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));

        assertThat(lesson.status()).isEqualTo(LessonStatus.DRAFT);
        assertThat(lesson.instructorId()).isEqualTo(kit.instructor);
        assertThat(kit.lessons.findById(lesson.id())).isPresent();
    }

    @Test
    void a_student_cannot_manage_and_unknown_topics_are_rejected() {
        assertThatThrownBy(() -> kit.manage.create(studentActor, LessonsTestKit.content(false, "LIGHT")))
                .isInstanceOf(NotAllowedToManageException.class);
        assertThatThrownBy(() -> kit.manage.mine(studentActor, Paging.of(0, 10))).isInstanceOf(NotAllowedToManageException.class);
        assertThatThrownBy(() -> kit.manage.create(author, LessonsTestKit.content(false, "NOPE")))
                .isInstanceOf(InvalidLessonException.class);
    }

    @Test
    void only_the_author_or_an_admin_edits_and_others_get_not_found() {
        Lesson lesson = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));

        assertThatThrownBy(() -> kit.manage.update(stranger, lesson.id(), LessonsTestKit.content(false, "COLOR")))
                .isInstanceOf(LessonNotFoundException.class);
        assertThatThrownBy(() -> kit.manage.get(stranger, lesson.id())).isInstanceOf(LessonNotFoundException.class);
        assertThat(kit.manage.update(admin, lesson.id(), LessonsTestKit.content(true, "COLOR")).content().topics())
                .containsExactly("COLOR");
        assertThat(kit.manage.update(author, lesson.id(), LessonsTestKit.content(false, "LIGHT")).content().premiumOnly()).isFalse();
    }

    @Test
    void publishing_sets_the_date_once_and_is_idempotent() {
        Lesson draft = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));

        Lesson published = kit.publish.publish(author, draft.id());
        assertThat(published.status()).isEqualTo(LessonStatus.PUBLISHED);
        assertThat(published.publishedAt()).isEqualTo(LessonsTestKit.START);

        Lesson again = kit.publish.publish(author, draft.id());
        assertThat(again.publishedAt()).isEqualTo(published.publishedAt());
    }

    @Test
    void publishing_without_topics_fails_and_an_archived_lesson_is_final() {
        Lesson noTopics = kit.manage.create(author, LessonsTestKit.content(false));
        assertThatThrownBy(() -> kit.publish.publish(author, noTopics.id())).isInstanceOf(InvalidLessonException.class);

        Lesson lesson = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));
        assertThat(kit.publish.archive(author, lesson.id()).status()).isEqualTo(LessonStatus.ARCHIVED);
        assertThat(kit.publish.archive(author, lesson.id()).status()).isEqualTo(LessonStatus.ARCHIVED);
        assertThatThrownBy(() -> kit.publish.publish(author, lesson.id())).isInstanceOf(LessonNotEditableException.class);
        assertThatThrownBy(() -> kit.manage.update(author, lesson.id(), LessonsTestKit.content(false, "LIGHT")))
                .isInstanceOf(LessonNotEditableException.class);
    }

    @Test
    void a_stranger_cannot_publish_or_archive() {
        Lesson lesson = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));

        assertThatThrownBy(() -> kit.publish.publish(stranger, lesson.id())).isInstanceOf(LessonNotFoundException.class);
        assertThatThrownBy(() -> kit.publish.archive(stranger, lesson.id())).isInstanceOf(LessonNotFoundException.class);
        assertThatThrownBy(() -> kit.publish.publish(studentActor, lesson.id())).isInstanceOf(NotAllowedToManageException.class);
    }

    // ------------------------------------------------------------------ alumnas

    @Test
    void drafts_and_archived_lessons_are_not_found_for_students() {
        Lesson draft = kit.manage.create(author, LessonsTestKit.content(false, "LIGHT"));

        assertThatThrownBy(() -> kit.get.get(kit.student, draft.id())).isInstanceOf(LessonNotFoundException.class);
        assertThatThrownBy(() -> kit.watch.saveProgress(kit.student, draft.id(), 5)).isInstanceOf(LessonNotFoundException.class);
        assertThatThrownBy(() -> kit.favorite.add(kit.student, draft.id())).isInstanceOf(LessonNotFoundException.class);
        assertThat(kit.browse.catalog(kit.student, CatalogFilter.none(), Paging.of(0, 10))).isEmpty();
    }

    @Test
    void premium_lessons_are_shown_locked_and_refuse_progress_without_premium() {
        Lesson lesson = kit.publishedLesson(true);

        assertThat(kit.get.get(kit.student, lesson.id()).locked()).isTrue();
        assertThat(kit.browse.catalog(kit.student, CatalogFilter.none(), Paging.of(0, 10))).extracting(LessonItem::locked).containsExactly(true);
        assertThatThrownBy(() -> kit.watch.saveProgress(kit.student, lesson.id(), 5)).isInstanceOf(LessonLockedException.class);
        assertThatThrownBy(() -> kit.watch.complete(kit.student, lesson.id())).isInstanceOf(LessonLockedException.class);

        kit.access.premium.add(kit.student);
        assertThat(kit.get.get(kit.student, lesson.id()).locked()).isFalse();
        assertThat(kit.watch.saveProgress(kit.student, lesson.id(), 5).positionSeconds()).isEqualTo(5);
    }

    @Test
    void progress_is_capped_at_the_duration_and_does_not_unmark_completion() {
        Lesson lesson = kit.publishedLesson(false);

        assertThat(kit.watch.saveProgress(kit.student, lesson.id(), 99_999).positionSeconds()).isEqualTo(600);
        assertThatThrownBy(() -> kit.watch.saveProgress(kit.student, lesson.id(), -1)).isInstanceOf(InvalidLessonException.class);

        kit.watch.complete(kit.student, lesson.id());
        LessonProgress after = kit.watch.saveProgress(kit.student, lesson.id(), 10);
        assertThat(after).isEqualTo(new LessonProgress(10, true));
        assertThat(kit.rewards.activities).isEqualTo(3);
    }

    @Test
    void completing_twice_asks_for_the_xp_only_once() {
        Lesson lesson = kit.publishedLesson(false);

        kit.watch.complete(kit.student, lesson.id());
        kit.watch.complete(kit.student, lesson.id());

        assertThat(kit.rewards.awards).containsExactly(
                new LessonsTestKit.RecordingRewards.Award(kit.student, lesson.id(), Lesson.COMPLETION_XP));
        assertThat(kit.watch.complete(kit.student, lesson.id()).completed()).isTrue();
    }

    @Test
    void favorites_are_idempotent_and_continue_watching_skips_completed_lessons() {
        Lesson one = kit.publishedLesson(false);
        Lesson two = kit.publishedLesson(false);

        kit.favorite.add(kit.student, one.id());
        kit.favorite.add(kit.student, one.id());
        assertThat(kit.browse.favorites(kit.student, Paging.of(0, 10))).hasSize(1);
        kit.favorite.remove(kit.student, one.id());
        kit.favorite.remove(kit.student, one.id());
        assertThat(kit.browse.favorites(kit.student, Paging.of(0, 10))).isEmpty();

        kit.watch.saveProgress(kit.student, one.id(), 30);
        kit.watch.saveProgress(kit.student, two.id(), 40);
        kit.watch.complete(kit.student, two.id());
        List<LessonItem> resume = kit.browse.continueWatching(kit.student);
        assertThat(resume).extracting(i -> i.lesson().id()).containsExactly(one.id());
    }

    @Test
    void paging_is_bounded() {
        assertThat(Paging.of(-3, 100_000)).isEqualTo(new Paging(0, Paging.MAX_SIZE));
        assertThat(Paging.of(null, null).size()).isEqualTo(Paging.DEFAULT_SIZE);
        assertThat(Paging.of(2, 10).offset()).isEqualTo(20);
        assertThat(Instant.now()).isNotNull();
    }
}
