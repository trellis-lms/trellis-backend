package io.trellis.assessment.application.questionset.mapper;

import io.trellis.assessment.api.dto.AccessPath;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.view.AttemptQuestionView;
import io.trellis.assessment.application.attempt.view.AttemptSectionView;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.view.QuestionSetReadView;
import io.trellis.assessment.application.questionset.view.QuestionSetShareView;
import io.trellis.assessment.application.questionset.view.SharedQuestionSetView;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.identity.api.UserContact;
import java.util.ArrayList;
import java.util.List;

/** Views of an exam for people who do not own it, and of who it is shared with. */
public final class QuestionSetReadMapper {
  private QuestionSetReadMapper() {}

  public static QuestionSetShareView toShareView(
      final QuestionSetShares.Share share, final UserContact contact) {
    return new QuestionSetShareView(
        share.id().toString(), contact.name(), contact.email(), share.createdAt());
  }

  public static QuestionSetReadView toReadView(
      final QuestionSetRevision revision,
      final String ownerName,
      final List<AccessPath> paths,
      final List<AttemptSectionView> sections) {
    return new QuestionSetReadView(
        revision.questionSetId().toString(),
        revision.title(),
        revision.description(),
        revision.subject(),
        revision.questionCount(),
        revision.totalPoints(),
        revision.createdAt(),
        ownerName,
        paths,
        sections);
  }

  /** The paper's own order, without any part of its answers. */
  public static List<AttemptSectionView> toSectionViews(final AttemptPapers.Paper paper) {
    final List<AttemptSectionView> sections = new ArrayList<>();
    for (int i = 0; i < paper.sectionTitles().size(); i++) {
      final int position = i + 1;
      sections.add(
          new AttemptSectionView(
              paper.sectionTitles().get(i),
              paper.questions().stream()
                  .filter(question -> question.sectionPosition() == position)
                  .map(QuestionSetReadMapper::toQuestionView)
                  .toList()));
    }
    return sections;
  }

  public static SharedQuestionSetView toSharedView(
      final QuestionSetShares.SharedExam exam,
      final String ownerName,
      final List<AccessPath> paths) {
    return new SharedQuestionSetView(
        exam.questionSetId().toString(),
        exam.title(),
        exam.subject(),
        exam.questionCount(),
        exam.totalPoints(),
        ownerName,
        exam.sharedAt(),
        exam.updatedAt(),
        paths);
  }

  private static AttemptQuestionView toQuestionView(final AttemptPapers.Question question) {
    return new AttemptQuestionView(
        question.questionRevisionId().toString(),
        question.body().type(),
        question.body().prompt(),
        question.body().content(),
        question.points());
  }
}
