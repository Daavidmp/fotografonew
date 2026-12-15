package com.photographynow.challenges.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record SubmitChallengeRequest(@NotNull UUID photoId) {
}
