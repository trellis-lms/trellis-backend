package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.question.support.QuestionPictures;
import io.trellis.assessment.application.question.support.QuestionWriter;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.model.ExamItem;
import io.trellis.assessment.domain.questionset.model.ExamSection;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import io.trellis.assessment.domain.questionset.policy.ExamContentRules;
import io.trellis.common.validation.Violations;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Turns a saved exam into its next revision, writing the questions it adds or edits. Callers hold
 * the transaction, have validated the content and have moved the head, so a failure here rolls the
 * whole save back.
 */
@Service
@RequiredArgsConstructor
public class QuestionSetWriter {

  private final QuestionSetRepository questionSetRepository;
  private final QuestionRepository questionRepository;
  private final QuestionWriter questionWriter;
  private final Clock clock;

  public void addRevision(final QuestionSet questionSet, final ExamContent exam) {
    final List<Long> referenced =
        exam.sections().stream()
            .flatMap(section -> section.items().stream())
            .map(ExamItem::questionRevisionId)
            .filter(Objects::nonNull)
            .map(QuestionSetWriter::revisionId)
            .toList();
    final Map<Long, QuestionRevision> revisions = questionRepository.findRevisionsByIds(referenced);
    final Map<Long, Question> questions =
        questionRepository.findByIds(
            revisions.values().stream().map(QuestionRevision::questionId).toList());

    final List<RevisionItem> items = new ArrayList<>();
    final Set<String> pictures = new HashSet<>();
    final Set<Long> used = new HashSet<>();
    final Violations violations = new Violations();
    boolean hasEssay = false;
    BigDecimal total = BigDecimal.ZERO;
    for (int s = 0; s < exam.sections().size(); s++) {
      final ExamSection section = exam.sections().get(s);
      for (int i = 0; i < section.items().size(); i++) {
        final ExamItem item = section.items().get(i);
        final String path = "sections[" + s + "].items[" + i + "]";
        // Checked before writing: a second edit of one question would surface as a write conflict.
        final QuestionRevision pinned =
            item.questionRevisionId() == null
                ? null
                : revisions.get(revisionId(item.questionRevisionId()));
        if (pinned != null && !used.add(pinned.questionId())) {
          violations.add(
              path,
              AssessmentViolationCodes.DUPLICATE,
              AssessmentMessages.QUESTION_REPEATED.formatted(path));
          continue;
        }
        final QuestionWriter.Written written = resolve(questionSet, item, revisions, questions);
        hasEssay |= written.revision().body().type() == QuestionType.ESSAY;
        QuestionPictures.refsOf(written.revision().body()).values().forEach(pictures::addAll);
        total = total.add(item.points());
        items.add(
            new RevisionItem(
                s + 1, i + 1, written.question().id(), written.revision().id(), item.points()));
      }
    }
    violations.check(
        !hasEssay || exam.essayRubricLabel() != null,
        AssessmentMessages.Fields.ESSAY_RUBRIC_LABEL,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.RUBRIC_REQUIRED.formatted(AssessmentMessages.Fields.ESSAY_RUBRIC_LABEL));
    violations.throwIfAny();
    if (pictures.size() > ExamContentRules.MAX_PICTURES) {
      throw AssessmentErrors.tooManyPictures(pictures.size(), ExamContentRules.MAX_PICTURES);
    }

    questionSetRepository.addRevision(
        new QuestionSetRevision(
            null,
            questionSet.id(),
            questionSet.latestRevision(),
            exam.title(),
            exam.description(),
            exam.subject(),
            exam.essayRubricLabel(),
            exam.sections().stream().map(ExamSection::title).toList(),
            items.size(),
            total,
            clock.instant()),
        items);
  }

  private QuestionWriter.Written resolve(
      final QuestionSet questionSet,
      final ExamItem item,
      final Map<Long, QuestionRevision> revisions,
      final Map<Long, Question> questions) {
    if (item.questionRevisionId() == null) {
      return questionWriter.create(questionSet.ownerId(), questionSet.bankId(), item.question());
    }

    final QuestionRevision pinned = revisions.get(revisionId(item.questionRevisionId()));
    final Question question = pinned == null ? null : questions.get(pinned.questionId());
    if (question == null || !question.ownerId().equals(questionSet.ownerId())) {
      throw AssessmentErrors.questionNotFound(item.questionRevisionId());
    }
    if (item.question() == null || item.question().neutralized().equals(pinned.body())) {
      return new QuestionWriter.Written(question, pinned);
    }
    // An edit made on an old revision would silently undo the newer one.
    if (question.currentRevision() != pinned.number()) {
      throw AssessmentErrors.versionMismatch(
          question.id().toString(), question.currentRevision(), pinned.number());
    }
    return questionWriter.revise(question, pinned, question.bankId(), item.question());
  }

  private static Long revisionId(final String id) {
    return Caller.parseId(id).orElseThrow(() -> AssessmentErrors.questionNotFound(id));
  }
}
