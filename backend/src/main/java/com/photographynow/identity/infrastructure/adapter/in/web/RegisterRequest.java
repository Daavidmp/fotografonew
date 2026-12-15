package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.domain.ExperienceLevel;
import jakarta.validation.constraints.NotBlank;

/**
 * Aquí solo se comprueba que los campos lleguen. Las reglas de negocio (formato del correo,
 * longitud de la contraseña...) viven en el dominio, para que valgan igual entren por donde entren.
 */
record RegisterRequest(
        @NotBlank String email,
        @NotBlank String password,
        @NotBlank String displayName,
        ExperienceLevel experienceLevel) {
}
