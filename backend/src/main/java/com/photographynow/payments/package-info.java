/**
 * Contexto de pagos: registro de los pagos de reservas, sin pasarela real ni credenciales (no hay Stripe integrado).
 *
 * <p><b>Contratos públicos</b> (paquete {@code application.port.in}), pensados para el contexto de reservas y para el
 * futuro webhook del proveedor: {@code CreateBookingPaymentUseCase}, {@code ConfirmPaymentUseCase},
 * {@code FailPaymentUseCase} y {@code RefundPaymentUseCase}. Ninguno lanza en los casos normales y todos cambian el
 * estado con UPDATE condicionales, así que repetir una llamada (los proveedores reintentan los webhooks) no hace daño.
 *
 * <p><b>Pendiente, a propósito:</b> no existe ningún endpoint HTTP que confirme, falle o reembolse un pago, porque
 * cualquiera podría darse por pagado. Solo se puede consultar la lista propia ({@code GET /api/payments/mine}).
 * Cuando se elija el proveedor se añadirá su adaptador y un webhook que <b>verifique la firma del mensaje</b> antes de
 * llamar a esos casos de uso; el reembolso real también se pedirá allí.
 *
 * <p><b>Dependencia circular entre contextos:</b> reservas llama a pagos (crear y reembolsar) y pagos llama a reservas
 * (confirmar). Cada lado usa solo el {@code port.in} del otro, desde un único adaptador de salida
 * ({@code adapter.out.payments} en reservas, {@code adapter.out.bookings} en pagos).
 */
package com.photographynow.payments;
