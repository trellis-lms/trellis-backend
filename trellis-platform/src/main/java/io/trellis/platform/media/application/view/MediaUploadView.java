package io.trellis.platform.media.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;

/**
 * Where the browser sends the picture's bytes: a PUT to {@code uploadUrl} with exactly {@code
 * headers}, before {@code expiresAt}. Then it confirms the upload with {@code id}.
 */
public record MediaUploadView(
    @NotNull String id,
    @NotNull String uploadUrl,
    @NotNull Map<String, String> headers,
    @NotNull Instant expiresAt) {}
