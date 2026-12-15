package com.photographynow.progress.domain;

/** Un nivel de la tabla {@code levels}: se alcanza al sumar {@code minXp} puntos. */
public record Level(int number, String name, int minXp) {
}
