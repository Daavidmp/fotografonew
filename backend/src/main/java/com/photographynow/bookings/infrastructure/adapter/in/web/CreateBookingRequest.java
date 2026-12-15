package com.photographynow.bookings.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

record CreateBookingRequest(@NotNull UUID slotId, @Size(max = 500) String note) {
}
