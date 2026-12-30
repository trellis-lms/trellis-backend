package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.application.video.view.TranslationProviderChangeSetView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record TranslationProviderChangePage(
    @NotNull List<TranslationProviderChangeSetView> items,
    String nextCursor,
    @NotNull boolean hasNext) {}
