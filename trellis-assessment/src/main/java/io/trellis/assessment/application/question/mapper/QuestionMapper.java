package io.trellis.assessment.application.question.mapper;

import io.trellis.assessment.application.question.view.QuestionRevisionListItemView;
import io.trellis.assessment.application.question.view.QuestionView;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;

public final class QuestionMapper {
  private QuestionMapper() {}

  public static QuestionRevisionListItemView toRevisionListItemView(
      final QuestionRevision revision) {
    return new QuestionRevisionListItemView(
        revision.number(),
        revision.id().toString(),
        revision.body().type(),
        revision.body().prompt(),
        revision.createdAt());
  }

  public static QuestionView toQuestionView(
      final Question question, final QuestionRevision revision) {
    final QuestionBody body = revision.body();
    return new QuestionView(
        question.id().toString(),
        question.bankId().toString(),
        revision.id().toString(),
        revision.number(),
        body.type(),
        body.prompt(),
        body.content(),
        body.answerKey(),
        body.explanation(),
        body.subject(),
        body.topic(),
        body.difficulty(),
        body.language(),
        question.updatedAt());
  }
}
