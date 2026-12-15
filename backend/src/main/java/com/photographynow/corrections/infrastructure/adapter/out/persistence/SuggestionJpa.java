package com.photographynow.corrections.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/**
 * Fila de {@code correction_suggestions}. La columna {@code id} la rellena la base de datos por sí sola
 * (valor por defecto), así que no se mapea.
 */
@Embeddable
class SuggestionJpa {

    @Column(name = "position", nullable = false)
    short position;

    @Column(name = "title", nullable = false)
    String title;

    @Column(name = "detail")
    String detail;

    @Column(name = "x_percent", precision = 5, scale = 2)
    BigDecimal xPercent;

    @Column(name = "y_percent", precision = 5, scale = 2)
    BigDecimal yPercent;

    protected SuggestionJpa() {
        // lo exige JPA
    }

    SuggestionJpa(short position, String title, String detail, BigDecimal xPercent, BigDecimal yPercent) {
        this.position = position;
        this.title = title;
        this.detail = detail;
        this.xPercent = xPercent;
        this.yPercent = yPercent;
    }
}
