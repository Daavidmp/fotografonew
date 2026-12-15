package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.SubmissionView;
import com.photographynow.challenges.application.port.in.ListMySubmissionsUseCase;
import com.photographynow.challenges.application.port.out.ChallengePhotosPort;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMySubmissionsService implements ListMySubmissionsUseCase {

    private final SubmissionPort submissions;
    private final ChallengePhotosPort photos;

    ListMySubmissionsService(SubmissionPort submissions, ChallengePhotosPort photos) {
        this.submissions = submissions;
        this.photos = photos;
    }

    @Override
    public List<SubmissionView> list(UUID userId, Paging paging) {
        return submissions.findByUser(userId, paging).stream()
                .map(e -> new SubmissionView(e.submission(), e.challengeTitle(),
                        photos.linkFor(e.submission().photoId()).orElse(null)))
                .toList();
    }
}
