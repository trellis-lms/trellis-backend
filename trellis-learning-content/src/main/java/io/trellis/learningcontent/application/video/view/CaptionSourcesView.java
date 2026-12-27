package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The admin's screen: the sources in their order of use, and how many new transcripts one person
 * may ask a day.
 */
public record CaptionSourcesView(
    @NotNull long version,
    @NotNull List<CaptionSourceView> sources,
    @NotNull List<CaptionProviderKeyView> keys,
    @NotNull List<CaptionSourceActivityView> today,
    @NotNull int dailyRequestsPerUser) {}
