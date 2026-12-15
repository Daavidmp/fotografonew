package com.photographynow.progress.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Regla de la racha: días consecutivos con actividad que terminan hoy o ayer (si hoy aún no has practicado, no se rompe). */
public final class Streak {

    private Streak() {
    }

    public static int current(Collection<LocalDate> activeDays, LocalDate today) {
        Set<LocalDate> days = new HashSet<>(activeDays);
        LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }
}
