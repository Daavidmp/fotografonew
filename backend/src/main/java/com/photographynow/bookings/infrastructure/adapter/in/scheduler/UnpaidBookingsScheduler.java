package com.photographynow.bookings.infrastructure.adapter.in.scheduler;

import com.photographynow.bookings.application.port.in.ReleaseUnpaidBookingsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cada minuto libera los huecos de las reservas que llevan más de 15 minutos sin pagar. La lógica (y el reloj) están en
 * el caso de uso; esto solo lo dispara. Requiere {@code @EnableScheduling}, que ya está activo en la aplicación.
 */
@Component
class UnpaidBookingsScheduler {

    private static final Logger log = LoggerFactory.getLogger(UnpaidBookingsScheduler.class);

    private final ReleaseUnpaidBookingsUseCase release;

    UnpaidBookingsScheduler(ReleaseUnpaidBookingsUseCase release) {
        this.release = release;
    }

    @Scheduled(fixedDelayString = "PT1M")
    void releaseUnpaid() {
        try {
            int released = release.release();
            if (released > 0) {
                log.info("Reservas sin pagar canceladas: {}", released);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudieron liberar las reservas sin pagar; se reintenta en un minuto", e);
        }
    }
}
