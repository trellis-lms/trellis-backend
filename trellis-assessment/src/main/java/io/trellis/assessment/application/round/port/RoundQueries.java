package io.trellis.assessment.application.round.port;

import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface RoundQueries {
  /** Newest first; the state filter is judged at {@code now}. */
  CursorPage<ExamRound> pageOwnedBy(
      Long ownerId, RoundFilter filter, String after, int limit, Instant now);

  /** The owner's rounds that are scheduled or open at {@code now}. */
  List<Long> liveIdsOwnedBy(Long ownerId, Instant now);

  /** Title and size of the revision each round pins, by round id. */
  Map<Long, RoundExamView> examsOf(Collection<Long> roundIds);
}
