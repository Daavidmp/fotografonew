package com.photographynow.progress.application.port.out;

import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.Level;
import java.util.UUID;

/** Avisos a la persona. Las implementaciones no lanzan excepciones: un aviso perdido no debe deshacer el XP. */
public interface ProgressNotifierPort {

    void badgeAwarded(UUID userId, Badge badge);

    void levelUp(UUID userId, Level level);
}
