package com.photographynow.corrections.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Entrega del corrector. Las reglas (al menos una sugerencia, máximo 10, recorte dentro de la foto...)
 * viven en el dominio; aquí solo se comprueba que lleguen los campos.
 *
 * @param suggestions consejos, en el orden en que se numerarán
 * @param crop        recorte sugerido, opcional
 */
record CompleteCorrectionRequest(@Valid List<SuggestionRequest> suggestions, @Valid CropRequest crop) {

    /** {@code x} e {@code y} señalan un punto de la foto; van juntas o ninguna. */
    record SuggestionRequest(@NotBlank String title, String detail, Double x, Double y) {
    }

    record CropRequest(@NotNull Double x, @NotNull Double y, @NotNull Double width, @NotNull Double height) {
    }
}
