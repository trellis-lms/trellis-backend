package io.trellis.assessment.application.question.port;

import io.trellis.assessment.application.question.view.QuestionListItemView;
import io.trellis.common.page.CursorPage;

public interface QuestionQueries {
  /** The owner's questions at their current revision, newest question first. */
  CursorPage<QuestionListItemView> pageOwnedBy(
      Long ownerId, QuestionFilter filter, String after, int limit);
}
