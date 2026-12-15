package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.PhotoLink;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.challenges.application.port.out.ChallengePhotosPort;
import com.photographynow.challenges.application.port.out.ChallengeRewardsPort;
import com.photographynow.challenges.application.port.out.ChallengeWritePort;
import com.photographynow.challenges.application.port.out.DailyChallengePort;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import com.photographynow.challenges.domain.ChallengeStatus;
import com.photographynow.challenges.domain.Submission;
import com.photographynow.challenges.domain.Tip;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de retos. */
class ChallengesTestKit {

    static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    final Clock clock;
    final InMemoryChallenges store = new InMemoryChallenges();
    final FakePhotos photos = new FakePhotos();
    final FakeLevels levels = new FakeLevels();
    final RecordingRewards rewards = new RecordingRewards();

    final BrowseChallengesService browse;
    final GetDailyChallengeService daily;
    final SubmitChallengeService submit;
    final ListMySubmissionsService listMine;
    final ManageChallengesService manage;
    final ChangeChallengeStatusService status;
    final SetDailyChallengeService setDaily;

    final UUID ana = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();

    ChallengesTestKit() {
        this(NOW);
    }

    ChallengesTestKit(Instant now) {
        clock = Clock.fixed(now, ZoneOffset.UTC);
        browse = new BrowseChallengesService(store, levels, store);
        daily = new GetDailyChallengeService(store, store, levels, store, clock);
        submit = new SubmitChallengeService(store, levels, photos, store, rewards, clock);
        listMine = new ListMySubmissionsService(store, photos);
        manage = new ManageChallengesService(store, store, clock);
        status = new ChangeChallengeStatusService(store, store);
        setDaily = new SetDailyChallengeService(store, store);
    }

    /** Un reto ya publicado, guardado con sus consejos. */
    Challenge published(String title, int minLevel, int xp, Tip... tips) {
        Challenge draft = Challenge.create(new Challenge.Content(title, "Descripción de " + title, ChallengeCategory.FREE,
                minLevel, xp, 15, null, null, List.of(tips)), NOW);
        Challenge published = new Challenge(draft.id(), draft.content(), ChallengeStatus.PUBLISHED, NOW, NOW);
        store.challenges.put(published.id(), published);
        return published;
    }

    static final class InMemoryChallenges implements ChallengeCatalogPort, ChallengeWritePort, DailyChallengePort, SubmissionPort {

        final Map<UUID, Challenge> challenges = new LinkedHashMap<>();
        final Map<LocalDate, UUID> dailies = new HashMap<>();
        final List<Submission> submissions = new ArrayList<>();
        final Map<UUID, String> titles = new HashMap<>();

        @Override
        public Optional<Challenge> findById(UUID id) {
            return Optional.ofNullable(challenges.get(id));
        }

        @Override
        public List<Challenge> findPublished(ChallengeCategory category, Paging paging) {
            return page(challenges.values().stream().filter(Challenge::isPublished)
                    .filter(c -> category == null || c.content().category() == category)
                    .sorted(Comparator.comparingInt(Challenge::minLevel).thenComparing(Challenge::createdAt).thenComparing(Challenge::id))
                    .toList(), paging);
        }

        @Override
        public List<Challenge> findAll(Paging paging) {
            return page(challenges.values().stream().sorted(Comparator.comparing(Challenge::createdAt).reversed()).toList(), paging);
        }

        @Override
        public List<Challenge> findPublishedUpToLevel(int level) {
            return challenges.values().stream().filter(Challenge::isPublished).filter(c -> c.minLevel() <= level)
                    .sorted(Comparator.comparing(Challenge::id)).toList();
        }

        private static List<Challenge> page(List<Challenge> all, Paging paging) {
            int from = Math.min(paging.offset(), all.size());
            return all.subList(from, Math.min(from + paging.size(), all.size()));
        }

        @Override
        public void insert(Challenge challenge) {
            challenges.put(challenge.id(), challenge);
        }

        @Override
        public boolean update(Challenge challenge) {
            if (!challenges.containsKey(challenge.id())) {
                return false;
            }
            challenges.put(challenge.id(), challenge);
            return true;
        }

        @Override
        public boolean transition(UUID id, Set<ChallengeStatus> allowedFrom, ChallengeStatus to) {
            Challenge c = challenges.get(id);
            if (c == null || !allowedFrom.contains(c.status())) {
                return false;
            }
            challenges.put(id, new Challenge(id, c.content(), to, c.createdAt(), c.updatedAt()));
            return true;
        }

        @Override
        public Optional<UUID> findChallengeId(LocalDate day) {
            return Optional.ofNullable(dailies.get(day));
        }

        @Override
        public void upsert(LocalDate day, UUID challengeId) {
            dailies.put(day, challengeId);
        }

        @Override
        public boolean insertIfAbsent(Submission s) {
            if (submissions.stream().anyMatch(x -> x.userId().equals(s.userId()) && x.challengeId().equals(s.challengeId()))) {
                return false;
            }
            submissions.add(s);
            return true;
        }

        @Override
        public void setXpAwarded(UUID submissionId, int xp) {
            submissions.replaceAll(s -> s.id().equals(submissionId) ? s.withXpAwarded(xp) : s);
        }

        @Override
        public List<Entry> findByUser(UUID userId, Paging paging) {
            return submissions.stream().filter(s -> s.userId().equals(userId))
                    .sorted(Comparator.comparing(Submission::submittedAt).reversed())
                    .map(s -> new Entry(s, challenges.get(s.challengeId()).title())).toList();
        }

        @Override
        public Set<UUID> submittedChallengeIds(UUID userId, Collection<UUID> challengeIds) {
            Set<UUID> sent = new HashSet<>();
            submissions.stream().filter(s -> s.userId().equals(userId) && challengeIds.contains(s.challengeId()))
                    .forEach(s -> sent.add(s.challengeId()));
            return sent;
        }
    }

    static final class FakePhotos implements ChallengePhotosPort {

        final Map<UUID, UUID> ownerByPhoto = new HashMap<>();   // solo las fotos activas
        final Set<UUID> deleted = new HashSet<>();

        UUID photoOf(UUID owner) {
            UUID id = UUID.randomUUID();
            ownerByPhoto.put(id, owner);
            return id;
        }

        @Override
        public boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId) {
            return ownerId.equals(ownerByPhoto.get(photoId)) && !deleted.contains(photoId);
        }

        @Override
        public Optional<PhotoLink> linkFor(UUID photoId) {
            return ownerByPhoto.containsKey(photoId) && !deleted.contains(photoId)
                    ? Optional.of(new PhotoLink("https://files.test/" + photoId, NOW.plusSeconds(600))) : Optional.empty();
        }
    }

    static final class FakeLevels implements ChallengeLevelPort {

        final Map<UUID, Integer> levels = new HashMap<>();

        @Override
        public int levelOf(UUID userId) {
            return levels.getOrDefault(userId, 1);
        }
    }

    /** Anota lo que se pidió al contexto de progreso. */
    static final class RecordingRewards implements ChallengeRewardsPort {

        record XpCall(UUID userId, UUID submissionId, int amount) {
        }

        final List<XpCall> xpCalls = new ArrayList<>();
        final List<String> badges = new ArrayList<>();
        final List<UUID> activity = new ArrayList<>();
        /** Si es {@code true}, el XP ya estaba concedido (idempotencia del contrato). */
        boolean alreadyAwarded;

        @Override
        public int awardXp(UUID userId, UUID submissionId, int amount) {
            xpCalls.add(new XpCall(userId, submissionId, amount));
            return alreadyAwarded ? 0 : amount;
        }

        @Override
        public boolean awardBadge(UUID userId, String badgeCode) {
            badges.add(badgeCode);
            return true;
        }

        @Override
        public void recordActivity(UUID userId) {
            activity.add(userId);
        }
    }
}
