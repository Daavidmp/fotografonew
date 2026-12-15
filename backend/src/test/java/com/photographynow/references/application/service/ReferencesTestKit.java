package com.photographynow.references.application.service;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.PhotoLink;
import com.photographynow.references.application.port.out.AttemptPort;
import com.photographynow.references.application.port.out.FavoritePort;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.application.port.out.ReferencePhotosPort;
import com.photographynow.references.application.port.out.ReferenceRewardsPort;
import com.photographynow.references.application.port.out.ReferenceWritePort;
import com.photographynow.references.domain.Attempt;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Guide;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import com.photographynow.references.domain.ReferenceStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de referencias. */
class ReferencesTestKit {

    static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    final InMemoryReferences store = new InMemoryReferences();
    final FakePhotos photos = new FakePhotos();
    final RecordingRewards rewards = new RecordingRewards();

    final BrowseReferencesService browse = new BrowseReferencesService(store, store);
    final ManageFavoritesService favorites = new ManageFavoritesService(store, store);
    final RecreateReferenceService recreate = new RecreateReferenceService(store, photos, store, rewards, clock);
    final ListMyAttemptsService listMine = new ListMyAttemptsService(store, photos);
    final ManageReferencesService manage = new ManageReferencesService(store, store, clock);
    final ChangeReferenceStatusService status = new ChangeReferenceStatusService(store, store);

    final UUID ana = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();

    /** Una referencia ya publicada, guardada con sus guías. */
    Reference published(String title, ReferenceKind kind, Difficulty difficulty, Guide... guides) {
        Reference draft = Reference.create(new Reference.Content(title, kind, null, "https://img.test/" + title + ".jpg", difficulty,
                List.of(guides)), NOW);
        Reference published = new Reference(draft.id(), draft.content(), ReferenceStatus.PUBLISHED, NOW);
        store.references.put(published.id(), published);
        return published;
    }

    static final class InMemoryReferences implements ReferenceCatalogPort, ReferenceWritePort, FavoritePort, AttemptPort {

        final Map<UUID, Reference> references = new LinkedHashMap<>();
        final Map<UUID, LinkedHashSet<UUID>> favoritesByUser = new HashMap<>();
        final List<Attempt> attempts = new ArrayList<>();

        @Override
        public Optional<Reference> findById(UUID id) {
            return Optional.ofNullable(references.get(id));
        }

        @Override
        public List<Reference> findPublished(ReferenceKind kind, Difficulty difficulty, Paging paging) {
            return page(references.values().stream().filter(Reference::isPublished)
                    .filter(r -> kind == null || r.content().kind() == kind)
                    .filter(r -> difficulty == null || r.content().difficulty() == difficulty)
                    .sorted(Comparator.comparing(Reference::id)).toList(), paging);
        }

        @Override
        public List<Reference> findAll(Paging paging) {
            return page(references.values().stream().sorted(Comparator.comparing(Reference::id)).toList(), paging);
        }

        @Override
        public List<Reference> findFavorites(UUID userId, Paging paging) {
            List<UUID> ids = new ArrayList<>(favoritesByUser.getOrDefault(userId, new LinkedHashSet<>()));
            java.util.Collections.reverse(ids);   // la última añadida primero
            return page(ids.stream().map(references::get).filter(Reference::isPublished).toList(), paging);
        }

        private static List<Reference> page(List<Reference> all, Paging paging) {
            int from = Math.min(paging.offset(), all.size());
            return all.subList(from, Math.min(from + paging.size(), all.size()));
        }

        @Override
        public void insert(Reference reference) {
            references.put(reference.id(), reference);
        }

        @Override
        public boolean update(Reference reference) {
            if (!references.containsKey(reference.id())) {
                return false;
            }
            references.put(reference.id(), reference);
            return true;
        }

        @Override
        public boolean transition(UUID id, Set<ReferenceStatus> allowedFrom, ReferenceStatus to) {
            Reference r = references.get(id);
            if (r == null || !allowedFrom.contains(r.status())) {
                return false;
            }
            references.put(id, new Reference(id, r.content(), to, r.createdAt()));
            return true;
        }

        @Override
        public void add(UUID userId, UUID referenceId) {
            favoritesByUser.computeIfAbsent(userId, k -> new LinkedHashSet<>()).add(referenceId);
        }

        @Override
        public void remove(UUID userId, UUID referenceId) {
            favoritesByUser.getOrDefault(userId, new LinkedHashSet<>()).remove(referenceId);
        }

        @Override
        public Set<UUID> favoriteIds(UUID userId, Collection<UUID> referenceIds) {
            Set<UUID> mine = new HashSet<>(favoritesByUser.getOrDefault(userId, new LinkedHashSet<>()));
            mine.retainAll(referenceIds);
            return mine;
        }

        @Override
        public void insert(Attempt attempt) {
            attempts.add(attempt);
        }

        @Override
        public List<Entry> findByUser(UUID userId, Paging paging) {
            return attempts.stream().filter(a -> a.userId().equals(userId))
                    .sorted(Comparator.comparing(Attempt::createdAt).reversed())
                    .map(a -> new Entry(a, references.get(a.referenceId()).content().title())).toList();
        }
    }

    static final class FakePhotos implements ReferencePhotosPort {

        final Map<UUID, UUID> ownerByPhoto = new HashMap<>();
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

    /** Anota lo que se pidió al contexto de progreso. */
    static final class RecordingRewards implements ReferenceRewardsPort {

        record XpCall(UUID userId, UUID attemptId, int amount) {
        }

        final List<XpCall> xpCalls = new ArrayList<>();
        final List<String> badges = new ArrayList<>();
        final List<UUID> activity = new ArrayList<>();

        @Override
        public int awardXp(UUID userId, UUID attemptId, int amount) {
            xpCalls.add(new XpCall(userId, attemptId, amount));
            return amount;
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
