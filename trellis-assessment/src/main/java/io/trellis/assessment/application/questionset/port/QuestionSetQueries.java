package io.trellis.assessment.application.questionset.port;

import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
import io.trellis.common.page.CursorPage;

public interface QuestionSetQueries {
  /** The owner's exams at their latest revision, newest exam first. */
  CursorPage<QuestionSetListItemView> pageOwnedBy(Long ownerId, String after, int limit);
}
