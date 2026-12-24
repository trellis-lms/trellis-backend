package io.trellis.assessment.application.gradebook.usecase;

import io.trellis.assessment.api.dto.GradebookStatus;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.gradebook.port.GradebookFilter;
import io.trellis.assessment.application.support.Caller;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** The filters a teacher sends, all combined. */
public record GradebookQuery(
    String q,
    String classId,
    String roundId,
    GradebookStatus status,
    BigDecimal minScore,
    BigDecimal maxScore,
    Instant handedInFrom,
    Instant handedInTo) {
  private static final BigDecimal TOP_SCORE = BigDecimal.TEN;

  /** Far outside any real hand-in, and well inside what the database can hold. */
  private static final Instant EARLIEST = Instant.parse("1970-01-01T00:00:00Z");

  private static final Instant LATEST = Instant.parse("9999-01-01T00:00:00Z");

  public GradebookQuery {
    q = q == null || q.isBlank() ? null : q.strip();
    classId = classId == null || classId.isBlank() ? null : classId;
    roundId = roundId == null || roundId.isBlank() ? null : roundId;
  }

  GradebookFilter toFilter() {
    if (outOfRange(minScore) || outOfRange(maxScore)) {
      throw AssessmentErrors.gradebookScoreRange();
    }
    if (minScore != null && maxScore != null && minScore.compareTo(maxScore) > 0) {
      throw AssessmentErrors.gradebookScoreRange();
    }
    if (outOfRange(handedInFrom) || outOfRange(handedInTo)) {
      throw AssessmentErrors.gradebookTimeRange();
    }
    return new GradebookFilter(
        idOf(classId), idOf(roundId), status, minScore, maxScore, handedInFrom, handedInTo);
  }

  /** The names of the filters in use, never their values. */
  List<String> usedNames() {
    final List<String> names = new ArrayList<>();
    addIf(names, "q", q);
    addIf(names, "classId", classId);
    addIf(names, "roundId", roundId);
    addIf(names, "status", status);
    addIf(names, "minScore", minScore);
    addIf(names, "maxScore", maxScore);
    addIf(names, "handedInFrom", handedInFrom);
    addIf(names, "handedInTo", handedInTo);
    return names;
  }

  private static void addIf(final List<String> names, final String name, final Object value) {
    if (value != null) {
      names.add(name);
    }
  }

  private static boolean outOfRange(final BigDecimal score) {
    return score != null && (score.signum() < 0 || score.compareTo(TOP_SCORE) > 0);
  }

  private static boolean outOfRange(final Instant time) {
    return time != null && (time.isBefore(EARLIEST) || time.isAfter(LATEST));
  }

  /** A text that is no id matches nothing, as an unknown id would. */
  private static Long idOf(final String id) {
    return id == null ? null : Caller.parseId(id).orElse(0L);
  }
}
