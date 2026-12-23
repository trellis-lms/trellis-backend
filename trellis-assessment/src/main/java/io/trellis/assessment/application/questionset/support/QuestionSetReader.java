package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.question.mapper.QuestionMapper;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.questionset.mapper.QuestionSetMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.view.QuestionSetItemView;
import io.trellis.assessment.application.questionset.view.QuestionSetSectionView;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Composes one exam revision: its items, then their questions and revisions in one query each. */
@Service
@RequiredArgsConstructor
public class QuestionSetReader {

  private final QuestionSetRepository questionSetRepository;
  private final QuestionRepository questionRepository;

  public QuestionSetView read(final QuestionSet questionSet, final int number) {
    final QuestionSetRevision revision =
        questionSetRepository
            .findRevision(questionSet.id(), number)
            .orElseThrow(
                () ->
                    AssessmentErrors.questionSetRevisionNotFound(
                        questionSet.id().toString(), number));
    final List<RevisionItem> items = questionSetRepository.findItems(revision.id());
    final Map<Long, Question> questions =
        questionRepository.findByIds(items.stream().map(RevisionItem::questionId).toList());
    final Map<Long, QuestionRevision> revisions =
        questionRepository.findRevisionsByIds(
            items.stream().map(RevisionItem::questionRevisionId).toList());

    final List<List<QuestionSetItemView>> bySection =
        revision.sectionTitles().stream()
            .<List<QuestionSetItemView>>map(title -> new ArrayList<>())
            .toList();
    for (final RevisionItem item : items) {
      final Question question = questions.get(item.questionId());
      bySection
          .get(item.sectionPosition() - 1)
          .add(
              new QuestionSetItemView(
                  item.points(),
                  QuestionMapper.toQuestionView(question, revisions.get(item.questionRevisionId())),
                  question.currentRevision()));
    }

    final List<QuestionSetSectionView> sections = new ArrayList<>();
    for (int i = 0; i < bySection.size(); i++) {
      sections.add(
          QuestionSetMapper.toQuestionSetSectionView(
              revision.sectionTitles().get(i), bySection.get(i)));
    }
    return QuestionSetMapper.toQuestionSetView(questionSet, revision, sections);
  }
}
