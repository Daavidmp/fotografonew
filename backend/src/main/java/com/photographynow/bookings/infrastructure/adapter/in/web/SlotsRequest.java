package com.photographynow.bookings.infrastructure.adapter.in.web;

import java.time.Instant;
import java.util.List;

/**
 * Un hueco ({@code startsAt} y {@code endsAt}) o varios ({@code slots}, hasta 50), pero no las dos formas a la vez.
 */
record SlotsRequest(Instant startsAt, Instant endsAt, List<SlotRequest> slots) {

    record SlotRequest(Instant startsAt, Instant endsAt) {
    }
}
