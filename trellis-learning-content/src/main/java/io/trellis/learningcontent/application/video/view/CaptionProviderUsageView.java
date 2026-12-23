package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** An account's last days, oldest first, today included; a replaced key continues the series. */
public record CaptionProviderUsageView(
    @NotNull CaptionProvider provider, @NotNull List<CaptionUsageDayView> days) {}
