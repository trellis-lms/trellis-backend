package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * The admin's screen: the sources in their order of use, and how many new transcripts one person
 * may ask a day. {@code today} is the current UTC day, the one the caps count, and {@code
 * todayResetsAt} is when it ends.
 */
public record CaptionSourcesView(
    @NotNull long version,
    @NotNull List<CaptionSourceView> sources,
    @NotNull List<CaptionProviderKeyView> keys,
    @NotNull List<CaptionSourceActivityView> today,
    @NotNull Instant todayResetsAt,
    @NotNull List<CaptionSourcePeriodsView> periods,
    @NotNull int dailyRequestsPerUser) {}
