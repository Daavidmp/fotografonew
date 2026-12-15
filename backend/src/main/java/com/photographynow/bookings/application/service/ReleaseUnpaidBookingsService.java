package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.port.in.ReleaseUnpaidBookingsUseCase;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Libera por lotes los huecos de las reservas que llevan más de 15 minutos sin pagarse. Es un único UPDATE condicional
 * sobre el estado PENDING_PAYMENT, así que una reserva que se pague justo ahora (confirmPaid) gana o pierde limpiamente.
 */
@Service
@Transactional
class ReleaseUnpaidBookingsService implements ReleaseUnpaidBookingsUseCase {

    private final BookingPort bookings;
    private final Clock clock;

    ReleaseUnpaidBookingsService(BookingPort bookings, Clock clock) {
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public int release() {
        Instant now = clock.instant();
        return bookings.cancelUnpaid(Booking.unpaidCutoff(now), now);
    }
}
