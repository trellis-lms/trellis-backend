package io.trellis.assessment.application.selfstudy.port;

import io.trellis.assessment.application.selfstudy.view.PracticeSetHead;
import io.trellis.assessment.domain.selfstudy.model.QuestionRecord;
import io.trellis.common.page.CursorPage;
import java.util.Collection;
import java.util.List;

public interface PracticeSetQueries {

  /** The learner's sets, the one practised or saved most recently first. */
  CursorPage<PracticeSetHead> page(Long learnerId, String search, String after, int limit);

  /** One entry per question ever turned in these sets, from one query. */
  List<QuestionRecord> questionRecords(Collection<Long> setIds);

  /** Scores of the latest races, newest first. */
  List<Integer> latestScores(Long setId, int limit);

  /** Sets, questions and known questions over everything the learner wrote. */
  Totals totals(Long learnerId);

  record Totals(int sets, int questions, int mastered) {}
}
