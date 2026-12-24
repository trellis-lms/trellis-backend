package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The questions of one pinned exam revision, in the paper's own order. */
@Service
@RequiredArgsConstructor
public class AttemptPapers {
  private final QuestionSetRepository questionSetRepository;
  private final QuestionRepository questionRepository;

  public Paper read(final Long questionSetId, final int number) {
    final QuestionSetRevision revision =
        questionSetRepository
            .findRevision(questionSetId, number)
            .orElseThrow(
                () ->
                    AssessmentErrors.questionSetRevisionNotFound(questionSetId.toString(), number));
    final List<RevisionItem> items = questionSetRepository.findItems(revision.id());
    final Map<Long, QuestionRevision> questions =
        questionRepository.findRevisionsByIds(
            items.stream().map(RevisionItem::questionRevisionId).toList());
    return new Paper(
        revision.sectionTitles(),
        items.stream()
            .map(
                item ->
                    new Question(
                        item.sectionPosition(),
                        item.questionRevisionId(),
                        item.points(),
                        bodyOf(questions.get(item.questionRevisionId()))))
            .toList());
  }

  /** A question that is gone has no body, and marking leaves it to a person. */
  private static QuestionBody bodyOf(final QuestionRevision question) {
    return question == null ? null : question.body();
  }

  public record Paper(List<String> sectionTitles, List<Question> questions) {}

  public record Question(
      int sectionPosition, Long questionRevisionId, BigDecimal points, QuestionBody body) {}
}
