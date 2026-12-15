package com.photographynow.progress.application.service;

import com.photographynow.progress.application.Paging;
import com.photographynow.progress.application.port.out.ActivityPort;
import com.photographynow.progress.application.port.out.BadgePort;
import com.photographynow.progress.application.port.out.LevelCatalogPort;
import com.photographynow.progress.application.port.out.ProgressNotifierPort;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import com.photographynow.progress.domain.Level;
import com.photographynow.progress.domain.XpEntry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Todos los puertos de salida del contexto en memoria, para probar los servicios sin base de datos. */
class FakeProgress implements XpLedgerPort, LevelCatalogPort, BadgePort, ActivityPort, ProgressNotifierPort {

    static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    final List<XpEntry> entries = new ArrayList<>();
    final Set<String> earned = new HashSet<>();           // "userId|code"
    final Set<String> days = new HashSet<>();             // "userId|día"
    final List<String> notifications = new ArrayList<>(); // "BADGE:código" / "LEVEL:número"
    private long ids = 0;

    final List<Level> levelRows = List.of(new Level(1, "Principiante", 0), new Level(2, "Aprendiz", 300),
            new Level(3, "Aficionado", 800), new Level(4, "Intermedio", 1600), new Level(5, "Avanzado", 3000));
    final List<Badge> catalog = List.of(new Badge("STREAK_7", "Racha de 7", "d", "flame"),
            new Badge("LEVEL_5", "Nivel 5", "d", "trophy"), new Badge("FIRST_PHOTO", "Primera foto", "d", "camera"));

    // XP
    @Override
    public boolean insert(UUID userId, String sourceType, UUID sourceId, int amount) {
        boolean exists = entries.stream().anyMatch(e -> e.sourceType().equals(sourceType) && e.sourceId().equals(sourceId)
                && owners.getOrDefault(e.id(), "").equals(userId.toString()));
        if (exists) {
            return false;
        }
        long id = ++ids;
        owners.put(id, userId.toString());
        entries.add(new XpEntry(id, amount, sourceType, sourceId, NOW.plusSeconds(id)));
        return true;
    }

    private final java.util.Map<Long, String> owners = new java.util.HashMap<>();

    @Override
    public int totalXp(UUID userId) {
        return entries.stream().filter(e -> owners.get(e.id()).equals(userId.toString())).mapToInt(XpEntry::amount).sum();
    }

    @Override
    public List<XpEntry> page(UUID userId, Paging paging) {
        return entries.stream().filter(e -> owners.get(e.id()).equals(userId.toString()))
                .sorted(Comparator.comparingLong(XpEntry::id).reversed())
                .skip(paging.offset()).limit(paging.size()).toList();
    }

    // niveles
    @Override
    public List<Level> levels() {
        return levelRows;
    }

    // insignias
    @Override
    public Optional<Badge> find(String code) {
        return catalog.stream().filter(b -> b.code().equals(code)).findFirst();
    }

    @Override
    public List<Badge> all() {
        return catalog;
    }

    @Override
    public List<EarnedBadge> earnedBy(UUID userId) {
        return catalog.stream().filter(b -> earned.contains(userId + "|" + b.code())).map(b -> new EarnedBadge(b, NOW)).toList();
    }

    @Override
    public boolean grant(UUID userId, String badgeCode) {
        return earned.add(userId + "|" + badgeCode);
    }

    // actividad
    @Override
    public void record(UUID userId, LocalDate day) {
        days.add(userId + "|" + day);
    }

    @Override
    public List<LocalDate> daysUpTo(UUID userId, LocalDate lastDay) {
        return days.stream().filter(d -> d.startsWith(userId + "|")).map(d -> LocalDate.parse(d.substring(d.indexOf('|') + 1)))
                .filter(d -> !d.isAfter(lastDay)).toList();
    }

    // avisos
    @Override
    public void badgeAwarded(UUID userId, Badge badge) {
        notifications.add("BADGE:" + badge.code());
    }

    @Override
    public void levelUp(UUID userId, Level level) {
        notifications.add("LEVEL:" + level.number());
    }

    // ensamblado de los servicios reales sobre este fake
    BadgeGranter granter() {
        return new BadgeGranter(this, this);
    }

    RecordActivityService recordActivity() {
        return new RecordActivityService(this, granter(), CLOCK);
    }

    AwardXpService awardXp() {
        return new AwardXpService(this, this, this, granter(), recordActivity());
    }
}
