package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.api.dto.SelfRating;
import jakarta.validation.constraints.NotNull;

public record SentenceProgressView(
    @NotNull int cueIndex,
    @NotNull boolean watched,
    SelfRating selfRating,
    @NotNull int shadowTries,
    Integer dictationBest,
    @NotNull int dictationTries) {}
