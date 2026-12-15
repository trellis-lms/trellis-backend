package io.trellis.identity.application.view;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A started preview as its owner sees it. {@code id} is a decimal string on the wire. */
public record PreviewView(
    @NotNull Long id,
    @NotNull PreviewAudience audience,
    @NotNull String resourceType,
    @NotNull String resourceId,
    @NotNull PreviewContentVersion contentVersion,
    @NotNull Instant startedAt,
    @NotNull Instant expiresAt) {}
