package io.trellis.app.platform.dto.security;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Keyset page of security events. */
public record SecurityEventPage(
    @NotNull List<SecurityEventView> items, String nextCursor, @NotNull boolean hasNext) {}
