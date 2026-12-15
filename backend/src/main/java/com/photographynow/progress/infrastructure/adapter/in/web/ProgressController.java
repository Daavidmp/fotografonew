package com.photographynow.progress.infrastructure.adapter.in.web;

import com.photographynow.progress.application.MyProgress;
import com.photographynow.progress.application.Paging;
import com.photographynow.progress.application.port.in.GetMyProgressUseCase;
import com.photographynow.progress.application.port.in.ListXpHistoryUseCase;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import com.photographynow.progress.domain.Level;
import com.photographynow.progress.domain.XpEntry;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mi progreso. No hay forma de ganar XP desde fuera: solo los puertos internos de otros contextos. */
@RestController
@RequestMapping("/api/progress/me")
class ProgressController {

    private final GetMyProgressUseCase getProgress;
    private final ListXpHistoryUseCase listXp;

    ProgressController(GetMyProgressUseCase getProgress, ListXpHistoryUseCase listXp) {
        this.getProgress = getProgress;
        this.listXp = listXp;
    }

    @GetMapping
    ProgressResponse me(@AuthenticationPrincipal Jwt token) {
        return ProgressResponse.from(getProgress.get(userId(token)));
    }

    /** Libro de movimientos, el más reciente primero. */
    @GetMapping("/xp")
    List<XpEntryResponse> xp(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                             @AuthenticationPrincipal Jwt token) {
        return listXp.list(userId(token), Paging.of(page, size)).stream().map(XpEntryResponse::from).toList();
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }

    record ProgressResponse(int totalXp, LevelResponse level, Integer xpToNextLevel, int streakDays,
                            List<BadgeResponse> badges, List<BadgeResponse> availableBadges) {

        static ProgressResponse from(MyProgress p) {
            Integer nextMin = p.nextLevel() == null ? null : p.nextLevel().minXp();
            return new ProgressResponse(p.totalXp(), LevelResponse.from(p.level(), nextMin), p.xpToNextLevel(), p.streakDays(),
                    p.badges().stream().map(BadgeResponse::from).toList(),
                    p.availableBadges().stream().map(b -> BadgeResponse.of(b, null)).toList());
        }
    }

    record LevelResponse(int number, String name, int minXp, Integer nextLevelMinXp) {

        static LevelResponse from(Level level, Integer nextMinXp) {
            return new LevelResponse(level.number(), level.name(), level.minXp(), nextMinXp);
        }
    }

    record BadgeResponse(String code, String name, String description, String icon, Instant awardedAt) {

        static BadgeResponse from(EarnedBadge e) {
            return of(e.badge(), e.awardedAt());
        }

        static BadgeResponse of(Badge b, Instant awardedAt) {
            return new BadgeResponse(b.code(), b.name(), b.description(), b.icon(), awardedAt);
        }
    }

    record XpEntryResponse(long id, int amount, String sourceType, UUID sourceId, Instant createdAt) {

        static XpEntryResponse from(XpEntry e) {
            return new XpEntryResponse(e.id(), e.amount(), e.sourceType(), e.sourceId(), e.createdAt());
        }
    }
}
