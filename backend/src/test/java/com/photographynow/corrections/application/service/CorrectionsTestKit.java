package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.application.PhotoLink;
import com.photographynow.corrections.application.port.in.RequestCorrectionUseCase;
import com.photographynow.corrections.application.port.out.AssignCorrectorPort;
import com.photographynow.corrections.application.port.out.CancelCorrectionPort;
import com.photographynow.corrections.application.port.out.CompleteCorrectionPort;
import com.photographynow.corrections.application.port.out.CorrectionChatPort;
import com.photographynow.corrections.application.port.out.CorrectionNotificationsPort;
import com.photographynow.corrections.application.port.out.CorrectionPhotosPort;
import com.photographynow.corrections.application.port.out.CorrectionQuotaPort;
import com.photographynow.corrections.application.port.out.CorrectionRewardsPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.application.port.out.SaveCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.Suggestion;
import com.photographynow.corrections.domain.Topic;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de correcciones. */
class CorrectionsTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    final MutableClock clock = new MutableClock(START);
    final InMemoryCorrections corrections = new InMemoryCorrections();
    final FakePhotos photos = new FakePhotos();

    final FakeQuota quota = new FakeQuota(corrections);
    final RecordingRewards rewards = new RecordingRewards();
    final RecordingNotifications notifications = new RecordingNotifications();

    final RequestCorrectionService request = new RequestCorrectionService(photos, corrections, quota, rewards, clock);
    final GetCorrectionService get = new GetCorrectionService(corrections, photos);
    final ListMyCorrectionsService listMine = new ListMyCorrectionsService(corrections);
    final ListCorrectionQueueService queue = new ListCorrectionQueueService(corrections);
    final RecordingChat chat = new RecordingChat();
    final AcceptCorrectionService accept = new AcceptCorrectionService(corrections, corrections, chat, notifications, clock);
    final CancelCorrectionService cancel = new CancelCorrectionService(corrections, corrections);
    final CompleteCorrectionService complete = new CompleteCorrectionService(corrections, corrections, rewards, notifications, clock);

    final UUID ana = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();
    final Actor angel = new Actor(UUID.randomUUID(), true, false);
    final Actor marta = new Actor(UUID.randomUUID(), true, false);
    final Actor admin = new Actor(UUID.randomUUID(), false, true);

    /** Ana sube una foto y pide que se la corrijan. */
    Correction anaRequests() {
        return requestBy(ana);
    }

    Correction requestBy(UUID student) {
        UUID photo = photos.newPhotoOf(student);
        return request.request(new RequestCorrectionUseCase.Command(student, photo, Set.of(Topic.FRAMING), List.of(new Mark(10, 20)), null));
    }

    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Cupo configurable (por defecto sin límite) que cuenta las correcciones no canceladas del almacén en memoria. */
    static class FakeQuota implements CorrectionQuotaPort {
        private final InMemoryCorrections store;
        Optional<Integer> limit = Optional.empty();

        FakeQuota(InMemoryCorrections store) {
            this.store = store;
        }

        @Override
        public Optional<Integer> monthlyQuota(UUID studentId) {
            return limit;
        }

        @Override
        public int usedSinceLocking(UUID studentId, Instant since) {
            return (int) store.byId.values().stream()
                    .filter(c -> c.studentId().equals(studentId) && c.status() != CorrectionStatus.CANCELLED
                            && !c.requestedAt().isBefore(since))
                    .count();
        }
    }

    static class RecordingRewards implements CorrectionRewardsPort {
        final List<UUID> requested = new ArrayList<>();
        final List<UUID> delivered = new ArrayList<>();

        @Override
        public void photoRequested(UUID studentId) {
            requested.add(studentId);
        }

        @Override
        public void correctionDelivered(UUID studentId, UUID correctionId) {
            delivered.add(correctionId);
        }
    }

    static class RecordingNotifications implements CorrectionNotificationsPort {
        final List<String> events = new ArrayList<>();

        @Override
        public void accepted(UUID studentId, UUID correctionId) {
            events.add("accepted:" + correctionId);
        }

        @Override
        public void completed(UUID studentId, UUID correctionId) {
            events.add("completed:" + correctionId);
        }
    }

    /** Anota las conversaciones que se piden abrir; puede configurarse para fallar. */
    static class RecordingChat implements CorrectionChatPort {
        record Opened(UUID correctionId, UUID studentId, UUID correctorId) {
        }

        final List<Opened> opened = new ArrayList<>();
        boolean failing = false;

        @Override
        public void openConversation(UUID correctionId, UUID studentId, UUID correctorId) {
            if (failing) {
                throw new IllegalStateException("el chat no responde");
            }
            opened.add(new Opened(correctionId, studentId, correctorId));
        }
    }

    static class FakePhotos implements CorrectionPhotosPort {
        private final Map<UUID, UUID> ownerByPhoto = new HashMap<>();
        private final Set<UUID> deleted = new HashSet<>();

        UUID newPhotoOf(UUID owner) {
            UUID id = UUID.randomUUID();
            ownerByPhoto.put(id, owner);
            return id;
        }

        void delete(UUID photoId) {
            deleted.add(photoId);
        }

        @Override
        public boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId) {
            return !deleted.contains(photoId) && ownerId.equals(ownerByPhoto.get(photoId));
        }

        @Override
        public Optional<PhotoLink> linkFor(UUID photoId) {
            if (deleted.contains(photoId) || !ownerByPhoto.containsKey(photoId)) {
                return Optional.empty();
            }
            return Optional.of(new PhotoLink("https://archivos.test/" + photoId, START.plusSeconds(600)));
        }
    }

    /**
     * Almacén en memoria con la misma semántica atómica que el real. {@code beforeAssign} y {@code beforeCancel}
     * permiten simular que otra persona se adelanta justo antes de la operación.
     */
    static class InMemoryCorrections
            implements LoadCorrectionPort, SaveCorrectionPort, AssignCorrectorPort, CancelCorrectionPort, CompleteCorrectionPort {
        final Map<CorrectionId, Correction> byId = new HashMap<>();
        Runnable beforeAssign;
        Runnable beforeCancel;
        Runnable beforeComplete;

        @Override
        public Optional<Correction> findById(CorrectionId id) {
            return Optional.ofNullable(byId.get(id)).map(InMemoryCorrections::copy);
        }

        @Override
        public List<Correction> findByStudent(UUID studentId, Paging paging) {
            return page(byId.values().stream().filter(c -> c.studentId().equals(studentId))
                    .sorted(Comparator.comparing(Correction::requestedAt).reversed()).toList(), paging);
        }

        @Override
        public List<Correction> findOpen(UUID excludingStudent, Paging paging) {
            return page(byId.values().stream()
                    .filter(c -> c.status() == CorrectionStatus.REQUESTED && !c.studentId().equals(excludingStudent))
                    .sorted(Comparator.comparing(Correction::requestedAt)).toList(), paging);
        }

        @Override
        public Correction save(Correction correction) {
            byId.put(correction.id(), copy(correction));
            return correction;
        }

        @Override
        public boolean assignIfRequested(CorrectionId id, UUID correctorId, Instant at) {
            if (beforeAssign != null) {
                Runnable hook = beforeAssign;
                beforeAssign = null;
                hook.run();
            }
            Correction c = byId.get(id);
            if (c == null || c.status() != CorrectionStatus.REQUESTED) {
                return false;
            }
            Correction taken = copy(c);
            taken.accept(correctorId, at);
            byId.put(id, taken);
            return true;
        }

        @Override
        public boolean cancelIfRequested(CorrectionId id, UUID studentId) {
            if (beforeCancel != null) {
                Runnable hook = beforeCancel;
                beforeCancel = null;
                hook.run();
            }
            Correction c = byId.get(id);
            if (c == null || c.status() != CorrectionStatus.REQUESTED || !c.studentId().equals(studentId)) {
                return false;
            }
            Correction cancelled = copy(c);
            cancelled.cancel(studentId);
            byId.put(id, cancelled);
            return true;
        }

        @Override
        public boolean completeIfInProgress(CorrectionId id, UUID correctorId, List<Suggestion> suggestions, Crop crop, Instant at) {
            if (beforeComplete != null) {
                Runnable hook = beforeComplete;
                beforeComplete = null;
                hook.run();
            }
            Correction c = byId.get(id);
            if (c == null || c.status() != CorrectionStatus.IN_PROGRESS || !correctorId.equals(c.correctorId())) {
                return false;
            }
            Correction done = copy(c);
            done.complete(correctorId, suggestions, crop, at);
            byId.put(id, done);
            return true;
        }

        Correction stored(CorrectionId id) {
            return byId.get(id);
        }

        private static List<Correction> page(List<Correction> sorted, Paging paging) {
            int from = Math.min(paging.offset(), sorted.size());
            int to = Math.min(from + paging.size(), sorted.size());
            return new ArrayList<>(sorted.subList(from, to).stream().map(InMemoryCorrections::copy).toList());
        }

        private static Correction copy(Correction c) {
            return Correction.restore(c.id(), c.photoId(), c.studentId(), c.correctorId(), c.status(), c.topics(), c.marks(),
                    c.note(), c.requestedAt(), c.acceptedAt(), c.suggestions(), c.crop(), c.completedAt());
        }
    }
}
