package com.photographynow.identity.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotBlank;

record LoginRequest(@NotBlank String email, @NotBlank String password) {
}
