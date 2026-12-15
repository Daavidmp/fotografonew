package com.photographynow.challenges.domain;

/** Todavía no se ha alcanzado el nivel mínimo del reto. */
public class ChallengeLockedException extends RuntimeException {

    public ChallengeLockedException(int minLevel) {
        super("Este reto se desbloquea en el nivel " + minLevel);
    }
}
