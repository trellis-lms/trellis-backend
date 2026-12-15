package io.trellis.identity.web.rest.dto.preview;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Request to preview one resource as an audience; {@code contentVersion} defaults to published. */
public record StartPreviewRequest(
    @NotNull PreviewAudience audience,
    @NotBlank String resourceType,
    @NotBlank String resourceId,
    PreviewContentVersion contentVersion) {}
