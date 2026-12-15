package com.photographynow.references.application.port.in;

import com.photographynow.references.application.AttemptView;
import com.photographynow.references.application.Paging;
import java.util.List;
import java.util.UUID;

/** Mis intentos, con enlace temporal a cada foto. */
public interface ListMyAttemptsUseCase {

    List<AttemptView> list(UUID userId, Paging paging);
}
