package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.domain.Correction;
import java.util.List;
import java.util.UUID;

/** Las correcciones que ha pedido una persona, de la más reciente a la más antigua. */
public interface ListMyCorrectionsUseCase {

    List<Correction> list(UUID studentId, Paging paging);
}
