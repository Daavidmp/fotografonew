package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.CorrectionView;
import com.photographynow.corrections.application.port.in.GetCorrectionUseCase;
import com.photographynow.corrections.application.port.out.CorrectionPhotosPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetCorrectionService implements GetCorrectionUseCase {

    private final LoadCorrectionPort loadCorrection;
    private final CorrectionPhotosPort photos;

    GetCorrectionService(LoadCorrectionPort loadCorrection, CorrectionPhotosPort photos) {
        this.loadCorrection = loadCorrection;
        this.photos = photos;
    }

    @Override
    public CorrectionView get(Actor actor, CorrectionId id) {
        Correction correction = loadCorrection.findById(id)
                .filter(c -> c.isVisibleTo(actor.userId(), actor.corrector(), actor.admin()))
                .orElseThrow(() -> new CorrectionNotFoundException(id));
        return new CorrectionView(correction, photos.linkFor(correction.photoId()));   // vacío si la foto ya no existe
    }
}
