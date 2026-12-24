package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** The sentence card a missed answer made, or found already there. */
public record PracticeSentenceCardView(@NotNull String cardId, @NotNull boolean created) {}
