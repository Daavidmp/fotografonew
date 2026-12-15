package com.photographynow.bookings.infrastructure.adapter.in.web;

import jakarta.validation.constraints.NotBlank;

record MeetingUrlRequest(@NotBlank String url) {
}
