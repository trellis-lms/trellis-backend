package io.trellis.app.platform.dto.media;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** What the browser is about to upload: its declared type and exact size in bytes. */
public record MediaUploadRequest(@NotBlank String contentType, @NotNull @Positive Long sizeBytes) {}
