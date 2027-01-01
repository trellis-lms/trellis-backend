package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** A trial translation: {@code characters} were sent (or would have been), in {@code millis}. */
public record TranslationPreviewView(
    @NotNull TranslationProviderTestOutcome outcome,
    @NotNull List<String> lines,
    @NotNull int characters,
    @NotNull long millis) {}
