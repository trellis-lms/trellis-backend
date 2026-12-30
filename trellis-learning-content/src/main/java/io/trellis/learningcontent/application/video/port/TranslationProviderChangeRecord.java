package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import java.time.Instant;
import java.util.List;

public record TranslationProviderChangeRecord(
    long changeSetId,
    Instant changedAt,
    Long changedBy,
    List<TranslationProviderChangeView> changes) {}
