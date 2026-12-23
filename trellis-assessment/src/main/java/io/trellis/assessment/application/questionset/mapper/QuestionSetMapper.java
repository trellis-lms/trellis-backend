package io.trellis.assessment.application.questionset.mapper;

import io.trellis.assessment.application.questionset.view.QuestionSetItemView;
import io.trellis.assessment.application.questionset.view.QuestionSetRevisionListItemView;
import io.trellis.assessment.application.questionset.view.QuestionSetSectionView;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import java.util.List;

public final class QuestionSetMapper {
  private QuestionSetMapper() {}

  public static QuestionSetView toQuestionSetView(
      final QuestionSet questionSet,
      final QuestionSetRevision revision,
      final List<QuestionSetSectionView> sections) {
    return new QuestionSetView(
        questionSet.id().toString(),
        questionSet.bankId().toString(),
        revision.number(),
        revision.title(),
        revision.description(),
        revision.subject(),
        revision.essayRubricLabel(),
        revision.questionCount(),
        revision.totalPoints(),
        sections,
        revision.createdAt());
  }

  public static QuestionSetSectionView toQuestionSetSectionView(
      final String title, final List<QuestionSetItemView> items) {
    return new QuestionSetSectionView(title, items);
  }

  public static QuestionSetRevisionListItemView toRevisionListItemView(
      final QuestionSetRevision revision) {
    return new QuestionSetRevisionListItemView(
        revision.number(),
        revision.title(),
        revision.questionCount(),
        revision.totalPoints(),
        revision.createdAt());
  }
}
