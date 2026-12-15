package com.photographynow.bookings.application;

import com.photographynow.bookings.domain.BookingStatus;
import com.photographynow.bookings.domain.SlotStatus;
import java.time.Instant;
import java.util.UUID;

/** Un hueco del profesor con la reserva que lo ocupa, si la hay. */
public record MySlotView(UUID id, Instant startsAt, Instant endsAt, SlotStatus status, UUID bookingId,
                         BookingStatus bookingStatus) {
}
