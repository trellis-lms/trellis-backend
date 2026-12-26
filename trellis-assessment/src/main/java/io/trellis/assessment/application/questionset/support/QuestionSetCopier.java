package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.question.support.QuestionDuplicator;
import io.trellis.assessment.application.question.support.QuestionWriter;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.QuestionSetRevision;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import io.trellis.assessment.domain.questionset.policy.ExamContentRules;
import io.trellis.common.validation.Violations;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Writes the next revision of a target exam with questions of a source exam added to its last
 * section, at the points they had there. Questions of the target's own owner are referenced; those
 * of another person's exam are duplicated, so the target's owner owns everything in it.
 */
@Service
@RequiredArgsConstructor
public class QuestionSetCopier {

  private final QuestionSetRepository questionSetRepository;
  private final QuestionRepository questionRepository;
  private final QuestionDuplicator duplicator;
  private final Clock clock;

  /** The chosen items of the source's latest revision, in reading order. */
  public List<RevisionItem> itemsToCopy(
      final QuestionSet source, final List<String> questionRevisionIds) {
    final List<RevisionItem> items = questionSetRepository.findItems(latest(source).id());
    final Set<String> held =
        items.stream()
            .map(item -> item.questionRevisionId().toString())
            .collect(Collectors.toSet());
    questionRevisionIds.stream()
        .filter(id -> !held.contains(id))
        .findFirst()
        .ifPresent(
            id -> {
              throw AssessmentErrors.questionNotFound(id);
            });
    return items.stream()
        .filter(item -> questionRevisionIds.contains(item.questionRevisionId().toString()))
        .toList();
  }

  /**
   * @param next the target head, already moved to the revision written here
   */
  public void addCopies(
      final QuestionSet current,
      final QuestionSet next,
      final QuestionSet source,
      final List<RevisionItem> chosen) {
    final QuestionSetRevision base = latest(current);
    final List<RevisionItem> items = new ArrayList<>(questionSetRepository.findItems(base.id()));
    final Set<Long> present =
        items.stream().map(RevisionItem::questionId).collect(Collectors.toSet());
    final List<RevisionItem> added =
        chosen.stream().filter(item -> !present.contains(item.questionId())).toList();
    if (added.isEmpty()) {
      throw AssessmentErrors.nothingToCopy();
    }

    final int section = base.sectionTitles().size();
    int position = (int) items.stream().filter(item -> item.sectionPosition() == section).count();
    BigDecimal total = base.totalPoints();
    final String rubricLabel = rubricLabel(base, source, added);
    final List<RevisionItem> owned =
        source.ownerId().equals(current.ownerId()) ? added : duplicated(current, added);
    for (final RevisionItem item : owned) {
      items.add(
          new RevisionItem(
              section, ++position, item.questionId(), item.questionRevisionId(), item.points()));
      total = total.add(item.points());
    }
    new Violations()
        .check(
            items.size() <= ExamContentRules.MAX_QUESTIONS,
            AssessmentMessages.Fields.QUESTIONS,
            AssessmentViolationCodes.COUNT,
            AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
                AssessmentMessages.Fields.QUESTIONS, 1, ExamContentRules.MAX_QUESTIONS))
        .throwIfAny();

    questionSetRepository.addRevision(
        new QuestionSetRevision(
            null,
            next.id(),
            next.latestRevision(),
            base.title(),
            base.description(),
            base.subject(),
            rubricLabel,
            base.sectionTitles(),
            items.size(),
            total,
            clock.instant()),
        items);
  }

  private List<RevisionItem> duplicated(
      final QuestionSet current, final List<RevisionItem> chosen) {
    final Map<Long, QuestionRevision> revisions =
        questionRepository.findRevisionsByIds(
            chosen.stream().map(RevisionItem::questionRevisionId).toList());
    return chosen.stream()
        .map(
            item -> {
              final QuestionWriter.Written own =
                  duplicator.duplicate(
                      current.ownerId(),
                      current.bankId(),
                      revisions.get(item.questionRevisionId()).body());
              return new RevisionItem(
                  item.sectionPosition(),
                  item.position(),
                  own.question().id(),
                  own.revision().id(),
                  item.points());
            })
        .toList();
  }

  /** An essay needs a rubric label; a target without one takes the source's. */
  private String rubricLabel(
      final QuestionSetRevision base, final QuestionSet source, final List<RevisionItem> added) {
    if (base.essayRubricLabel() != null) {
      return base.essayRubricLabel();
    }
    final boolean addsEssay =
        questionRepository
            .findRevisionsByIds(added.stream().map(RevisionItem::questionRevisionId).toList())
            .values()
            .stream()
            .anyMatch(revision -> revision.body().type() == QuestionType.ESSAY);
    return addsEssay ? latest(source).essayRubricLabel() : null;
  }

  private QuestionSetRevision latest(final QuestionSet questionSet) {
    return questionSetRepository
        .findRevision(questionSet.id(), questionSet.latestRevision())
        .orElseThrow(
            () ->
                AssessmentErrors.questionSetRevisionNotFound(
                    questionSet.id().toString(), questionSet.latestRevision()));
  }
}
