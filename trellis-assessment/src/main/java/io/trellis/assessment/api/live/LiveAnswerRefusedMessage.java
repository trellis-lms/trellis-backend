package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** {@code answer.refused}. */
public record LiveAnswerRefusedMessage(@NotNull int position, @NotNull LiveRefusalReason reason) {}
