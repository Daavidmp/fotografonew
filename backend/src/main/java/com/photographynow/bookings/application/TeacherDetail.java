package com.photographynow.bookings.application;

import com.photographynow.bookings.domain.Slot;
import java.util.List;
import java.util.UUID;

/** El perfil de un profesor con sus huecos libres futuros (los más próximos primero, como mucho 100). */
public record TeacherDetail(UUID userId, String displayName, String headline, String bio, Integer sessionPriceCents,
                            int sessionMinutes, List<String> topics, List<Slot> openSlots, String avatarUrl) {
    /** Sin foto de perfil. */
    public TeacherDetail(UUID userId, String displayName, String headline, String bio, Integer sessionPriceCents,
                         int sessionMinutes, List<String> topics, List<Slot> openSlots) {
        this(userId, displayName, headline, bio, sessionPriceCents, sessionMinutes, topics, openSlots, null);
    }
}
