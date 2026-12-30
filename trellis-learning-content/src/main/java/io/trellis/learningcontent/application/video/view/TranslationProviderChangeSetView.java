package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One save.
 *
 * @param author the name of who saved, null when the account is gone
 */
public record TranslationProviderChangeSetView(
    @NotNull String id,
    @NotNull Instant at,
    String author,
    @NotNull List<TranslationProviderChangeView> changes) {}
