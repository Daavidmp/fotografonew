package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.SubmissionView;
import java.util.List;
import java.util.UUID;

/** Mis envíos, con enlace temporal a cada foto. */
public interface ListMySubmissionsUseCase {

    List<SubmissionView> list(UUID userId, Paging paging);
}
