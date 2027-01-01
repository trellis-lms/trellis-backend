package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** Whether the characters may be sent. */
public record TranslationReservationView(@NotNull boolean granted) {}
