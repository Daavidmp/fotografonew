package com.photographynow.payments.infrastructure.adapter.out.bookings;

import com.photographynow.bookings.application.port.in.ConfirmBookingUseCase;
import com.photographynow.payments.application.port.out.BookingConfirmationPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde pagos toca el contexto de reservas, y solo a través de su puerto público
 * ({@link ConfirmBookingUseCase}). Si las reservas pasan a ser un servicio aparte, solo cambia esta clase.
 */
@Component("paymentsBookingsAdapter")
class BookingsAdapter implements BookingConfirmationPort {

    private final ConfirmBookingUseCase confirmBooking;

    BookingsAdapter(ConfirmBookingUseCase confirmBooking) {
        this.confirmBooking = confirmBooking;
    }

    @Override
    public boolean confirmPaid(UUID bookingId) {
        return confirmBooking.confirmPaid(bookingId);
    }
}
