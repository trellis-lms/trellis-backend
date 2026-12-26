package io.trellis.assessment.application.mistake.view;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The whole notebook at a glance.
 *
 * @param hiddenExams exams handed in whose key is not wholly open yet
 * @param resultOnly missed matching and ordering questions, which only the result shows
 */
public record MistakeSummaryView(
    @NotNull List<SourceCountView> sources,
    @NotNull List<KindCountView> kinds,
    @NotNull List<MistakeView> recentlyFixed,
    @NotNull long hiddenExams,
    @NotNull long resultOnly) {

  public record SourceCountView(
      @NotNull MistakeSource source, @NotNull long open, @NotNull long fixed) {}

  public record KindCountView(@NotNull MistakeKind kind, @NotNull long misses) {}
}
