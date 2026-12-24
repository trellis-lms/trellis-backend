package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.view.AnswerResultView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.AnswerRules;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.round.model.ExamRound;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Stores answers of a running paper whose row the caller holds. An answer replaces the stored one
 * only when it was based on it, so a second tab or a late resend never erases newer work.
 */
@Service
@RequiredArgsConstructor
public class AnswerSaving {
  public static final int MAX_ANSWERS = 50;

  private final AttemptRepository attemptRepository;
  private final AttemptPapers papers;
  private final RoundClock clock;

  public List<AnswerResultView> save(
      final ExamAttempt attempt, final ExamRound round, final List<AnswerChange> changes) {
    final Map<Long, AnswerChange> checked = checked(attempt, round, changes);
    final Map<Long, AttemptAnswer> stored =
        attemptRepository.answersOf(attempt.id()).stream()
            .collect(Collectors.toMap(AttemptAnswer::questionRevisionId, Function.identity()));
    final Instant now = clock.now();
    final Instant savedAt =
        attempt.deadlineAt() != null && attempt.deadlineAt().isBefore(now)
            ? attempt.deadlineAt()
            : now;

    return checked.entrySet().stream()
        .map(
            entry ->
                store(
                    attempt, entry.getKey(), entry.getValue(), stored.get(entry.getKey()), savedAt))
        .toList();
  }

  private AnswerResultView store(
      final ExamAttempt attempt,
      final Long questionRevisionId,
      final AnswerChange change,
      final AttemptAnswer stored,
      final Instant savedAt) {
    final long version = stored == null ? 0 : stored.version();
    if (change.baseVersion() != version) {
      return new AnswerResultView(
          change.questionRevisionId(),
          stored == null ? null : stored.response(),
          version,
          stored == null ? null : stored.savedAt(),
          true);
    }
    final AttemptAnswer next =
        new AttemptAnswer(questionRevisionId, change.response(), version + 1, savedAt);
    attemptRepository.saveAnswer(attempt.id(), next);
    return new AnswerResultView(
        change.questionRevisionId(), next.response(), next.version(), savedAt, false);
  }

  /** Every answer by question revision id, all of them checked before any is written. */
  private Map<Long, AnswerChange> checked(
      final ExamAttempt attempt, final ExamRound round, final List<AnswerChange> changes) {
    if (changes == null || changes.isEmpty() || changes.size() > MAX_ANSWERS) {
      throw invalid(
          AssessmentMessages.Fields.ANSWERS,
          AssessmentViolationCodes.COUNT,
          AssessmentMessages.ATTEMPT_ITEMS.formatted(
              AssessmentMessages.Fields.ANSWERS, MAX_ANSWERS));
    }
    final Map<Long, QuestionBody> paper =
        papers.read(round.questionSetId(), attempt.revision()).questions().stream()
            .collect(
                Collectors.toMap(
                    AttemptPapers.Question::questionRevisionId, AttemptPapers.Question::body));

    final Map<Long, AnswerChange> checked = new LinkedHashMap<>();
    final Set<Long> seen = new HashSet<>();
    for (int i = 0; i < changes.size(); i++) {
      final AnswerChange change = changes.get(i);
      final String at = AssessmentMessages.Fields.ANSWERS + "[" + i + "]";
      if (change == null || change.response() == null) {
        throw required(at + "." + AssessmentMessages.Fields.RESPONSE);
      }
      if (change.baseVersion() == null) {
        throw required(at + "." + AssessmentMessages.Fields.BASE_VERSION);
      }
      final String idField = at + "." + AssessmentMessages.Fields.QUESTION_REVISION_ID;
      final Long id =
          Caller.parseId(change.questionRevisionId())
              .filter(paper::containsKey)
              .orElseThrow(
                  () ->
                      invalid(
                          idField,
                          AssessmentViolationCodes.UNKNOWN_ID,
                          AssessmentMessages.ATTEMPT_QUESTION_UNKNOWN.formatted(idField)));
      if (!seen.add(id)) {
        throw invalid(
            idField,
            AssessmentViolationCodes.DUPLICATE,
            AssessmentMessages.ATTEMPT_ENTRY_REPEATED.formatted(idField));
      }
      if (!AnswerRules.fits(paper.get(id), change.response())) {
        final String field = at + "." + AssessmentMessages.Fields.RESPONSE;
        throw invalid(
            field,
            AssessmentViolationCodes.NOT_ALLOWED,
            AssessmentMessages.ATTEMPT_RESPONSE_INVALID.formatted(field));
      }
      checked.put(id, change);
    }
    return checked;
  }

  private static RuntimeException required(final String field) {
    return invalid(
        field,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(field));
  }

  private static RuntimeException invalid(
      final String field, final String violation, final String message) {
    return AssessmentErrors.attemptInvalid(field, violation, message);
  }
}
