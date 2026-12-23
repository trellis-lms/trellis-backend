package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.application.question.view.QuestionListItemView;
import io.trellis.assessment.web.rest.dto.reading.QuestionPage;
import io.trellis.common.page.CursorPage;

public final class QuestionResponseMapper {
  private QuestionResponseMapper() {}

  public static QuestionPage toQuestionPage(final CursorPage<QuestionListItemView> page) {
    return new QuestionPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
