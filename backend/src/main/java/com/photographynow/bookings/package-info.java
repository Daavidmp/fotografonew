/**
 * Contexto de reservas: perfiles de profesor, disponibilidad y reservas de videollamada.
 *
 * <p><b>Un hueco, una reserva.</b> La tabla {@code bookings} tiene {@code slot_id} único, así que un hueco que se
 * libera (cancelación o impago) no vuelve a {@code OPEN}: se anula y se crea otro idéntico, que es el que ven las
 * demás alumnas. La restricción de exclusión de {@code availability_slots} ignora los anulados.
 *
 * <p><b>Concurrencia.</b> Reservar es un UPDATE condicional del hueco (OPEN → BOOKED) y solo con una fila afectada se
 * inserta la reserva; cancelar, confirmar y completar son UPDATE condicionales sobre el estado de la reserva. Los
 * solapes de huecos los impide la base de datos y la petición entera se deshace.
 *
 * <p><b>Otros contextos</b>, siempre por su {@code port.in} y desde un adaptador de salida: identidad (nombres y cuenta
 * activa), notificaciones y pagos. Pagos, a su vez, llama a {@code ConfirmBookingUseCase} cuando un pago se cobra.
 */
package com.photographynow.bookings;
