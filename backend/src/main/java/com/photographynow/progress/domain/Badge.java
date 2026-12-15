package com.photographynow.progress.domain;

/** Una insignia del catálogo. */
public record Badge(String code, String name, String description, String icon) {

    /** Insignias que concede el propio contexto de progreso. */
    public static final String STREAK_7 = "STREAK_7";
    public static final String LEVEL_5 = "LEVEL_5";
}
