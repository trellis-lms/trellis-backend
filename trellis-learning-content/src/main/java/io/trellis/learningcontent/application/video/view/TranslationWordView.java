package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** A word worth learning from one line of a translated transcript. */
public record TranslationWordView(
    @NotNull String word, @NotNull String meaning, @NotNull Integer lineIndex) {}
