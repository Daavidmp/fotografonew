package com.photographynow.references.application.service;

import com.photographynow.references.application.AttemptView;
import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.in.ListMyAttemptsUseCase;
import com.photographynow.references.application.port.out.AttemptPort;
import com.photographynow.references.application.port.out.ReferencePhotosPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMyAttemptsService implements ListMyAttemptsUseCase {

    private final AttemptPort attempts;
    private final ReferencePhotosPort photos;

    ListMyAttemptsService(AttemptPort attempts, ReferencePhotosPort photos) {
        this.attempts = attempts;
        this.photos = photos;
    }

    @Override
    public List<AttemptView> list(UUID userId, Paging paging) {
        return attempts.findByUser(userId, paging).stream()
                .map(e -> new AttemptView(e.attempt(), e.referenceTitle(), photos.linkFor(e.attempt().photoId()).orElse(null)))
                .toList();
    }
}
