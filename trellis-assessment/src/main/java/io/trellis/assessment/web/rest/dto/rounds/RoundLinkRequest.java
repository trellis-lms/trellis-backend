package io.trellis.assessment.web.rest.dto.rounds;

import jakarta.validation.constraints.NotNull;

/** Whether the round's link lets new people in. */
public record RoundLinkRequest(@NotNull Boolean enabled) {}
