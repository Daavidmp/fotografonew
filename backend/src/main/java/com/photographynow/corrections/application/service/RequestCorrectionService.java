package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.port.in.RequestCorrectionUseCase;
import com.photographynow.corrections.application.port.out.CorrectionPhotosPort;
import com.photographynow.corrections.application.port.out.CorrectionQuotaPort;
import com.photographynow.corrections.application.port.out.CorrectionRewardsPort;
import com.photographynow.corrections.application.port.out.SaveCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.PhotoNotAvailableException;
import com.photographynow.corrections.domain.QuotaExceededException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RequestCorrectionService implements RequestCorrectionUseCase {

    private static final ZoneId SPAIN = ZoneId.of("Europe/Madrid");

    private final CorrectionPhotosPort photos;
    private final SaveCorrectionPort saveCorrection;
    private final CorrectionQuotaPort quota;
    private final CorrectionRewardsPort rewards;
    private final Clock clock;

    RequestCorrectionService(CorrectionPhotosPort photos, SaveCorrectionPort saveCorrection, CorrectionQuotaPort quota,
                             CorrectionRewardsPort rewards, Clock clock) {
        this.photos = photos;
        this.saveCorrection = saveCorrection;
        this.quota = quota;
        this.rewards = rewards;
        this.clock = clock;
    }

    @Override
    public Correction request(Command command) {
        if (!photos.isActivePhotoOwnedBy(command.photoId(), command.studentId())) {
            throw new PhotoNotAvailableException();   // no se distingue "no existe" de "es de otra persona"
        }
        Instant now = clock.instant();
        enforceDailyQuota(command.studentId(), now);

        Correction correction = Correction.request(command.studentId(), command.photoId(),
                command.topics(), command.marks(), command.note(), now);
        Correction saved = saveCorrection.save(correction);
        rewards.photoRequested(command.studentId());
        return saved;
    }

    /** El día natural en hora de España: el cupo se renueva a medianoche. Sin límite (Premium) no se cuenta nada. */
    private void enforceDailyQuota(UUID studentId, Instant now) {
        quota.dailyQuota(studentId).ifPresent(limit -> {
            Instant dayStart = now.atZone(SPAIN).toLocalDate().atStartOfDay(SPAIN).toInstant();
            if (quota.usedSinceLocking(studentId, dayStart) >= limit) {
                throw new QuotaExceededException(limit);
            }
        });
    }
}
