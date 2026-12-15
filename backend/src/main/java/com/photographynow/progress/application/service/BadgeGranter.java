package com.photographynow.progress.application.service;

import com.photographynow.progress.application.port.out.BadgePort;
import com.photographynow.progress.application.port.out.ProgressNotifierPort;
import com.photographynow.progress.domain.Badge;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Concede una insignia y avisa solo si se concedió ahora. Compartido por los servicios del contexto. */
@Component
class BadgeGranter {

    private final BadgePort badges;
    private final ProgressNotifierPort notifier;

    BadgeGranter(BadgePort badges, ProgressNotifierPort notifier) {
        this.badges = badges;
        this.notifier = notifier;
    }

    /** True si se concedió ahora; false si ya la tenía o el código no existe. */
    boolean grant(UUID userId, String badgeCode) {
        if (userId == null || badgeCode == null) {
            return false;
        }
        Optional<Badge> badge = badges.find(badgeCode);
        if (badge.isEmpty() || !badges.grant(userId, badgeCode)) {
            return false;
        }
        notifier.badgeAwarded(userId, badge.get());
        return true;
    }
}
