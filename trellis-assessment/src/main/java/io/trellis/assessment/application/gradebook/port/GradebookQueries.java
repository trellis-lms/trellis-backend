package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.application.gradebook.view.GradebookFiguresView;
import io.trellis.common.page.CursorPage;
import java.time.Instant;

/**
 * The gradebook's reads. A row is a student of one of the caller's open, closed or archived rounds,
 * judged at {@code now}; rows come newest round first, then by round, name and student.
 */
public interface GradebookQueries {
  GradebookCandidates candidatesOf(Long ownerId);

  CursorPage<GradebookRow> page(
      GradebookScope scope, GradebookFilter filter, String after, int limit, Instant now);

  GradebookFiguresView figures(GradebookScope scope, GradebookFilter filter, Instant now);

  /** The rows of every round added up by round and by class, in one statement. */
  GradebookHomeFigures homeFigures(GradebookScope scope, Instant now);
}
