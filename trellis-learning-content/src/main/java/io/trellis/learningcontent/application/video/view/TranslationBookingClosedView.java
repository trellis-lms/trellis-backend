package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** False when there was no open booking of the key, so the call changed nothing. */
public record TranslationBookingClosedView(@NotNull boolean applied) {}
