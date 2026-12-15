package com.photographynow.corrections.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/** Fila de {@code correction_marks}: el punto nº {@code number} (1 a 3) de una corrección. */
@Embeddable
class MarkJpa {

    @Column(name = "number", nullable = false)
    short number;

    @Column(name = "x_percent", nullable = false, precision = 5, scale = 2)
    BigDecimal xPercent;

    @Column(name = "y_percent", nullable = false, precision = 5, scale = 2)
    BigDecimal yPercent;

    protected MarkJpa() {
        // lo exige JPA
    }

    MarkJpa(short number, BigDecimal xPercent, BigDecimal yPercent) {
        this.number = number;
        this.xPercent = xPercent;
        this.yPercent = yPercent;
    }
}
