package com.photographynow.progress.application.port.out;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Días con actividad de cada persona. */
public interface ActivityPort {

    /** Marca el día; no hace nada si ya estaba marcado. */
    void record(UUID userId, LocalDate day);

    /** Días con actividad hasta {@code lastDay} incluido. */
    List<LocalDate> daysUpTo(UUID userId, LocalDate lastDay);
}
