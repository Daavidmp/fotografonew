package com.photographynow.challenges.application;

import com.photographynow.challenges.domain.Submission;

/**
 * Un envío con el título del reto y el enlace a la foto. El enlace es {@code null} si la foto ya no existe.
 */
public record SubmissionView(Submission submission, String challengeTitle, PhotoLink photo) {
}
