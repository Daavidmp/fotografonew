package com.photographynow.challenges.domain;

/** Ciclo de vida de un reto: solo los PUBLISHED los ve (y los puede resolver) el alumnado. */
public enum ChallengeStatus {
    DRAFT, PUBLISHED, ARCHIVED
}
