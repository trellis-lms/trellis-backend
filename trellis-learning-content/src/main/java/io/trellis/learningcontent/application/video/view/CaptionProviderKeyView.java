package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * What a person may see of a paying account's key. Every field but the provider is null while no
 * key is saved.
 */
public record CaptionProviderKeyView(
    @NotNull CaptionProvider provider,
    String lastFour,
    String savedBy,
    Instant savedAt,
    @NotNull boolean rejected) {}
