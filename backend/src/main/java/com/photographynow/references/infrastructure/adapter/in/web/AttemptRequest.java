package com.photographynow.references.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record AttemptRequest(@NotNull UUID photoId) {
}
