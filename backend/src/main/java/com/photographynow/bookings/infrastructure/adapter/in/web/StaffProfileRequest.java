package com.photographynow.bookings.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param sessionPriceCents nulo = precio aún sin definir (nadie podrá reservar)
 * @param sessionMinutes    nulo = 30
 */
record StaffProfileRequest(@NotBlank @Size(max = 120) String headline, String bio, boolean acceptsCorrections,
                           boolean acceptsBookings, Integer sessionPriceCents, Integer sessionMinutes,
                           List<String> topics) {
}
