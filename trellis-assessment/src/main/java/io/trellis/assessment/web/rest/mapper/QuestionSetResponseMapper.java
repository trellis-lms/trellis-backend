package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
import io.trellis.assessment.web.rest.dto.reading.QuestionSetPage;
import io.trellis.common.page.CursorPage;

public final class QuestionSetResponseMapper {
  private QuestionSetResponseMapper() {}

  public static QuestionSetPage toQuestionSetPage(final CursorPage<QuestionSetListItemView> page) {
    return new QuestionSetPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
