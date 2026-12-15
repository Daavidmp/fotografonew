package com.photographynow.bookings.application.port.in;

/** Cancela las reservas sin pagar pasada la ventana de 15 minutos y devuelve sus huecos a libre. */
public interface ReleaseUnpaidBookingsUseCase {

    /** @return cuántas reservas se han cancelado en esta pasada */
    int release();
}
