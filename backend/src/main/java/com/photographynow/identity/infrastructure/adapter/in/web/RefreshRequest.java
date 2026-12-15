package com.photographynow.identity.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotBlank;

/** Sirve tanto para renovar la sesión como para cerrarla. */
record RefreshRequest(@NotBlank String refreshToken) {
}
