package com.photographynow.progress.application.port.out;

import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catálogo de insignias y las que tiene cada persona. */
public interface BadgePort {

    Optional<Badge> find(String code);

    List<Badge> all();

    List<EarnedBadge> earnedBy(UUID userId);

    /** Concede la insignia; false si ya la tenía. Atómico. El código debe existir. */
    boolean grant(UUID userId, String badgeCode);
}
