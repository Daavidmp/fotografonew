package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.application.port.in.ListMyCorrectionsUseCase;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMyCorrectionsService implements ListMyCorrectionsUseCase {

    private final LoadCorrectionPort loadCorrection;

    ListMyCorrectionsService(LoadCorrectionPort loadCorrection) {
        this.loadCorrection = loadCorrection;
    }

    @Override
    public List<Correction> list(UUID studentId, Paging paging) {
        return loadCorrection.findByStudent(studentId, paging);
    }
}
