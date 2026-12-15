package com.photographynow.challenges.application;

import com.photographynow.challenges.domain.Challenge;

/** Un reto tal y como lo ve una persona concreta: si está bloqueado para su nivel y si ya lo ha enviado. */
public record ChallengeView(Challenge challenge, boolean locked, boolean submitted) {
}
