package com.photographynow.progress.domain;

import java.time.Instant;

/** Una insignia que una persona ya tiene, con su fecha de concesión. */
public record EarnedBadge(Badge badge, Instant awardedAt) {
}
