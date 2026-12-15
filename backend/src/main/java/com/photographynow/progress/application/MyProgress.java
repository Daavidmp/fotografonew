package com.photographynow.progress.application;

import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import com.photographynow.progress.domain.Level;
import java.util.List;

/**
 * Resumen del progreso de una persona. {@code nextLevel} y {@code xpToNextLevel} son null en el último nivel.
 */
public record MyProgress(int totalXp, Level level, Level nextLevel, Integer xpToNextLevel, int streakDays,
                         List<EarnedBadge> badges, List<Badge> availableBadges) {
}
