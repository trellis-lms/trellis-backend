package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The newest answer of every (exercise kind, segment) the learner practised on one video, ordered
 * by exercise kind then segment start. At most {@code PracticeHistoryQueries.MAX_LATEST} items.
 */
public record LatestPracticeView(@NotNull List<PracticeHistoryEntryView> items) {}
