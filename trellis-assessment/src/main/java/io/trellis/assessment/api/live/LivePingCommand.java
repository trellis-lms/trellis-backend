package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** The {@code data} of {@code ping}: the client's clock in epoch milliseconds. */
public record LivePingCommand(@NotNull Long sentAt) {}
