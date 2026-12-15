package com.photographynow.corrections.infrastructure.adapter.in.web;

import com.photographynow.corrections.domain.Topic;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Petición de corrección. Aquí solo se comprueba que lleguen los campos; las reglas (máximo 3 marcas,
 * coordenadas entre 0 y 100, nota de hasta 500 caracteres) viven en el dominio.
 *
 * @param topics vacío o ausente equivale a "no lo sé"
 * @param marks  puntos tocados en la foto, en porcentaje del ancho y del alto
 */
record RequestCorrectionRequest(
        @NotNull UUID photoId,
        Set<Topic> topics,
        @Valid List<MarkRequest> marks,
        String note) {

    record MarkRequest(@NotNull Double x, @NotNull Double y) {
    }
}
