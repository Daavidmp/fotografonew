package com.photographynow.progress.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Regla de niveles: la tabla llega como datos, aquí solo se decide en qué nivel cae una cantidad de XP. */
public final class LevelTable {

    /** Si la tabla estuviera vacía, todo el mundo es nivel 1. */
    private static final Level FALLBACK = new Level(1, "Nivel 1", 0);

    private final List<Level> levels; // ordenados por XP mínimo ascendente

    public LevelTable(List<Level> levels) {
        this.levels = levels.stream().sorted(Comparator.comparingInt(Level::minXp)).toList();
    }

    /** El nivel más alto cuyo mínimo no supera el XP dado. */
    public Level levelFor(int xp) {
        Level result = levels.isEmpty() ? FALLBACK : levels.get(0);
        for (Level level : levels) {
            if (level.minXp() <= xp) {
                result = level;
            }
        }
        return result;
    }

    /** El nivel siguiente, o vacío si ya es el último. */
    public Optional<Level> nextAfter(Level current) {
        return levels.stream().filter(l -> l.minXp() > current.minXp()).findFirst();
    }
}
