package com.photographynow.references.application;

import com.photographynow.references.domain.Attempt;

/** El intento recién creado y el XP que progreso concedió por él. */
public record AttemptResult(Attempt attempt, int xpAwarded) {
}
