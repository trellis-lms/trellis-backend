package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** {@code pong}: the client's time echoed with the server's, both epoch milliseconds. */
public record LivePongMessage(@NotNull long sentAt, @NotNull long serverTime) {}
