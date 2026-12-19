package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonProgress;
import com.photographynow.lessons.application.LessonSummary;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.out.LessonAccessPort;
import com.photographynow.lessons.application.port.out.LessonCatalogPort;
import com.photographynow.lessons.application.port.out.LessonFavoritesPort;
import com.photographynow.lessons.application.port.out.LessonProgressPort;
import com.photographynow.lessons.application.port.out.LessonRewardsPort;
import com.photographynow.lessons.application.port.out.LoadLessonPort;
import com.photographynow.lessons.application.port.out.SaveLessonPort;
import com.photographynow.lessons.application.port.out.TopicCatalogPort;
import com.photographynow.lessons.domain.Chapter;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonContent;
import com.photographynow.lessons.domain.LessonStatus;
import com.photographynow.lessons.domain.Level;
import com.photographynow.lessons.domain.Topic;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de clases. */
class LessonsTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    final Clock clock = Clock.fixed(START, ZoneOffset.UTC);
    final InMemoryLessons lessons = new InMemoryLessons();
    final FakeAccess access = new FakeAccess();
    final RecordingRewards rewards = new RecordingRewards();

    final LessonGate gate = new LessonGate(lessons, access);
    final ManageLessonsService manage = new ManageLessonsService(lessons, lessons, lessons, lessons, clock);
    final PublishLessonService publish = new PublishLessonService(lessons, lessons, clock);
    final GetLessonService get = new GetLessonService(gate, lessons, lessons);
    final WatchLessonService watch = new WatchLessonService(gate, lessons, rewards, clock);
    final FavoriteLessonService favorite = new FavoriteLessonService(gate, lessons, clock);
    final BrowseLessonsService browse = new BrowseLessonsService(lessons, access);

    final UUID instructor = UUID.randomUUID();
    final UUID student = UUID.randomUUID();

    static LessonContent content(boolean premium, String... topics) {
        return new LessonContent("Regla de tercios", "desc", Level.BEGINNER, 600, "https://cdn.example.com/v/1.m3u8",
                null, premium, Set.of(topics), List.of(new Chapter(1, "Intro", 0), new Chapter(2, "Práctica", 120)));
    }

    /** Una clase ya publicada, de {@link #instructor}. */
    Lesson publishedLesson(boolean premium) {
        Lesson draft = Lesson.draft(instructor, content(premium, "LIGHT"), START);
        lessons.insert(draft);
        lessons.publish(draft.id(), START);
        return lessons.findById(draft.id()).orElseThrow();
    }

    static class InMemoryLessons implements LoadLessonPort, SaveLessonPort, TopicCatalogPort, LessonCatalogPort,
            LessonProgressPort, LessonFavoritesPort {

        final Map<UUID, Lesson> lessons = new HashMap<>();
        final Map<String, LessonProgress> progress = new HashMap<>();
        final Set<String> favorites = new HashSet<>();

        @Override
        public Optional<Lesson> findById(UUID lessonId) {
            return Optional.ofNullable(lessons.get(lessonId));
        }

        @Override
        public void insert(Lesson lesson) {
            lessons.put(lesson.id(), lesson);
        }

        @Override
        public boolean update(Lesson lesson) {
            Lesson stored = lessons.get(lesson.id());
            if (stored == null || stored.status() == LessonStatus.ARCHIVED) {
                return false;
            }
            lessons.put(lesson.id(), new Lesson(lesson.id(), stored.instructorId(), lesson.content(), stored.status(),
                    stored.publishedAt(), stored.createdAt(), lesson.updatedAt()));
            return true;
        }

        @Override
        public boolean publish(UUID lessonId, Instant at) {
            Lesson l = lessons.get(lessonId);
            if (l == null || l.status() != LessonStatus.DRAFT || l.content().topics().isEmpty()) {
                return false;
            }
            lessons.put(lessonId, new Lesson(l.id(), l.instructorId(), l.content(), LessonStatus.PUBLISHED, at, l.createdAt(), at));
            return true;
        }

        @Override
        public boolean archive(UUID lessonId) {
            Lesson l = lessons.get(lessonId);
            if (l == null || l.status() == LessonStatus.ARCHIVED) {
                return false;
            }
            lessons.put(lessonId, new Lesson(l.id(), l.instructorId(), l.content(), LessonStatus.ARCHIVED, l.publishedAt(), l.createdAt(), l.updatedAt()));
            return true;
        }

        @Override
        public List<Topic> findAll() {
            return List.of(new Topic("LIGHT", "Luz", 1), new Topic("COLOR", "Color", 2));
        }

        private LessonSummary summary(Lesson l, UUID me) {
            return new LessonSummary(l.id(), l.instructorId(), l.content().title(), l.content().description(),
                    l.content().level(), l.content().durationSeconds(), null, l.content().premiumOnly(), l.status(),
                    l.publishedAt(), List.copyOf(l.content().topics()), progress.get(me + "/" + l.id()),
                    favorites.contains(me + "/" + l.id()));
        }

        @Override
        public List<LessonSummary> search(UUID userId, CatalogFilter filter, Paging paging) {
            return lessons.values().stream().filter(Lesson::isPublished)
                    .filter(l -> filter.topic() == null || l.content().topics().contains(filter.topic()))
                    .filter(l -> filter.level() == null || l.content().level() == filter.level())
                    .map(l -> summary(l, userId)).toList();
        }

        @Override
        public List<LessonSummary> favorites(UUID userId, Paging paging) {
            return lessons.values().stream().filter(l -> favorites.contains(userId + "/" + l.id()))
                    .map(l -> summary(l, userId)).toList();
        }

        @Override
        public List<LessonSummary> completed(UUID userId, Paging paging) {
            return lessons.values().stream().map(l -> summary(l, userId))
                    .filter(s -> s.progress() != null && s.progress().completed()).toList();
        }

        @Override
        public List<LessonSummary> inProgress(UUID userId, int limit) {
            return lessons.values().stream().map(l -> summary(l, userId))
                    .filter(s -> s.progress() != null && s.progress().positionSeconds() > 0 && !s.progress().completed())
                    .limit(limit).toList();
        }

        @Override
        public List<LessonSummary> byInstructor(UUID instructorId, Paging paging) {
            return lessons.values().stream().filter(l -> l.instructorId().equals(instructorId))
                    .map(l -> summary(l, instructorId)).toList();
        }

        @Override
        public LessonProgress savePosition(UUID userId, UUID lessonId, int positionSeconds, Instant now) {
            boolean done = find(userId, lessonId).map(LessonProgress::completed).orElse(false);
            LessonProgress saved = new LessonProgress(positionSeconds, done);
            progress.put(userId + "/" + lessonId, saved);
            return saved;
        }

        @Override
        public boolean markCompleted(UUID userId, UUID lessonId, int positionIfNew, Instant now) {
            Optional<LessonProgress> current = find(userId, lessonId);
            if (current.isPresent() && current.get().completed()) {
                return false;
            }
            progress.put(userId + "/" + lessonId, new LessonProgress(current.map(LessonProgress::positionSeconds).orElse(positionIfNew), true));
            return true;
        }

        @Override
        public Optional<LessonProgress> find(UUID userId, UUID lessonId) {
            return Optional.ofNullable(progress.get(userId + "/" + lessonId));
        }

        @Override
        public void add(UUID userId, UUID lessonId, Instant now) {
            favorites.add(userId + "/" + lessonId);
        }

        @Override
        public void remove(UUID userId, UUID lessonId) {
            favorites.remove(userId + "/" + lessonId);
        }

        @Override
        public boolean isFavorite(UUID userId, UUID lessonId) {
            return favorites.contains(userId + "/" + lessonId);
        }
    }

    static class FakeAccess implements LessonAccessPort {
        final Set<UUID> premium = new HashSet<>();

        @Override
        public boolean hasPremium(UUID userId) {
            return premium.contains(userId);
        }
    }

    /** Anota el XP pedido y los días de actividad registrados. */
    static class RecordingRewards implements LessonRewardsPort {
        record Award(UUID userId, UUID lessonId, int xp) {
        }

        final List<Award> awards = new ArrayList<>();
        int activities;

        @Override
        public void lessonCompleted(UUID userId, UUID lessonId, int xp) {
            awards.add(new Award(userId, lessonId, xp));
        }

        @Override
        public void activityToday(UUID userId) {
            activities++;
        }
    }
}
