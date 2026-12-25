package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** {@code answer.accepted}: stored; it does not say whether it is right. */
public record LiveAnswerAcceptedMessage(@NotNull int position, @NotNull List<String> choices) {}
