package io.trellis.identity.web.rest.dto.preview;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A preview as the client sees it; the id is a decimal string. */
public record PreviewResponse(
    @NotNull String id,
    @NotNull PreviewAudience audience,
    @NotNull String resourceType,
    @NotNull String resourceId,
    @NotNull PreviewContentVersion contentVersion,
    @NotNull Instant startedAt,
    @NotNull Instant expiresAt) {}
