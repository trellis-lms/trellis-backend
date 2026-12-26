package io.trellis.assessment.application.mistake.usecase.practising;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.port.MistakeStore;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakeRetryView;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers an exam question of the notebook again. The server marks it against the revision that was
 * missed. Own sets and video sentences are practised through their own features instead.
 */
@Service
@RequiredArgsConstructor
public class RetryMistakeUseCase {
  private static final String RETRY_KEY = "retry:";

  private final MistakeQueries queries;
  private final MistakeStore store;
  private final MistakeViews views;
  private final QuestionRepository questionRepository;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.MISTAKE_USE)
  @Transactional
  @Observed(name = "mistake.retry")
  public MistakeRetryView execute(
      final RequestContext ctx, final String id, final RetryMistakeCommand command) {
    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final MistakeQueries.Scope scope = new MistakeQueries.Scope(Caller.ownerId(ctx), now);
    final MistakeQueries.EntryRow entry =
        Caller.parseId(id)
            .flatMap(itemId -> queries.entry(scope, itemId))
            .filter(found -> found.source() == MistakeSource.EXAM && found.kind().askable())
            .orElseThrow(() -> AssessmentErrors.mistakeNotFound(id));
    store.lockItem(scope.learnerId(), entry.itemId());

    final MistakeAnswer answer =
        command.optionIds() == null && command.text() == null
            ? null
            : new MistakeAnswer(command.optionIds(), command.text());
    final String key = RETRY_KEY + command.clientRetryId();
    final Optional<MistakeStore.StoredRetry> stored = store.retryOf(scope.learnerId(), key);
    final boolean correct;
    if (stored.isPresent()) {
      if (!stored.get().itemId().equals(entry.itemId())
          || !Objects.equals(stored.get().answer(), answer)) {
        throw AssessmentErrors.mistakeRetryConflict(command.clientRetryId());
      }
      correct = stored.get().correct();
    } else {
      correct = marked(entry, answer);
      store.recordRetry(scope.learnerId(), entry.itemId(), key, correct, answer, now);
    }
    return new MistakeRetryView(
        correct,
        views.of(scope, List.of(queries.entry(scope, entry.itemId()).orElseThrow())).getFirst());
  }

  private boolean marked(final MistakeQueries.EntryRow entry, final MistakeAnswer answer) {
    final QuestionBody body =
        questionRepository
            .findRevisionsByIds(List.of(entry.questionRevisionId()))
            .get(entry.questionRevisionId())
            .body();
    return ObjectiveMarking.mark(
            body, responseOf(entry.kind(), body, answer), StatementScoring.ALL_OR_NOTHING)
        .filter(share -> share.earned() == share.of())
        .isPresent();
  }

  private static AnswerResponse responseOf(
      final MistakeKind kind, final QuestionBody body, final MistakeAnswer answer) {
    if (answer == null) {
      return null;
    }
    final List<String> chosen = answer.optionIds();
    return switch (kind) {
      case TRUE_FALSE ->
          new AnswerResponse(
              null,
              chosen == null || chosen.size() != 1 ? null : Boolean.valueOf(chosen.getFirst()),
              null,
              null,
              null,
              null);
      case STATEMENTS ->
          new AnswerResponse(
              null,
              null,
              chosen == null
                  ? null
                  : body.content().statements().stream()
                      .map(
                          statement ->
                              new AnswerResponse.StatementValue(
                                  statement.id(), chosen.contains(statement.id())))
                      .toList(),
              null,
              null,
              null);
      default -> new AnswerResponse(chosen, null, null, answer.text(), null, null);
    };
  }
}
