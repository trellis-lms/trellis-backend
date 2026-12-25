package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/**
 * {@code question.closing}: answering has ended and the answers are being stored; {@code saving} is
 * set when storing has to be tried again.
 */
public record LiveQuestionClosingMessage(@NotNull int position, @NotNull boolean saving) {}
