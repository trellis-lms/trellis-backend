package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.validation.constraints.NotNull;

/** Names a source, or for a key change a provider. */
public record CaptionChangeView(
    @NotNull CaptionChangeKind kind, CaptionSource source, CaptionProvider provider) {}
