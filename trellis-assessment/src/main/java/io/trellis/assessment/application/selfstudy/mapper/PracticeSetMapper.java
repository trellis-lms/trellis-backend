package io.trellis.assessment.application.selfstudy.mapper;

import io.trellis.assessment.application.selfstudy.view.PracticeCheckView;
import io.trellis.assessment.application.selfstudy.view.PracticeOutcomeView;
import io.trellis.assessment.application.selfstudy.view.PracticeProgressView;
import io.trellis.assessment.application.selfstudy.view.PracticeQuestionView;
import io.trellis.assessment.application.selfstudy.view.PracticeRunView;
import io.trellis.assessment.application.selfstudy.view.PracticeSetHead;
import io.trellis.assessment.application.selfstudy.view.PracticeSetListItemView;
import io.trellis.assessment.application.selfstudy.view.PracticeSetView;
import io.trellis.assessment.domain.grading.model.AnswerVerdict;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.model.QuestionRecord;
import io.trellis.assessment.domain.selfstudy.policy.PracticeProgress;
import java.util.List;

public final class PracticeSetMapper {
  private PracticeSetMapper() {}

  public static PracticeSetView toPracticeSetView(final PracticeSet set) {
    return new PracticeSetView(
        set.id().toString(),
        set.title(),
        set.subject(),
        set.text(),
        set.questions().items().stream()
            .map(question -> new PracticeQuestionView(question.id(), question.content()))
            .toList(),
        set.version(),
        set.createdAt(),
        set.updatedAt(),
        set.lastPractisedAt(),
        set.bestScore());
  }

  /** {@code records} are those of this set alone. */
  public static PracticeSetListItemView toListItemView(
      final PracticeSetHead head, final List<QuestionRecord> records) {
    final PracticeProgress progress =
        new PracticeProgress(
            head.questionIds().stream().map(id -> new PracticeQuestion(id, "")).toList(), records);
    return new PracticeSetListItemView(
        head.id().toString(),
        head.title(),
        head.subject(),
        progress.total(),
        progress.mastered(),
        head.updatedAt(),
        head.lastPractisedAt(),
        head.bestScore());
  }

  /** {@code scores} are the latest races, newest first. */
  public static PracticeProgressView toProgressView(
      final PracticeSet set, final List<QuestionRecord> records, final List<Integer> scores) {
    final PracticeProgress progress = new PracticeProgress(set.questions().items(), records);
    return new PracticeProgressView(
        set.bestScore(),
        scores.size() < 2 ? null : scores.get(0) - scores.get(1),
        progress.mastered(),
        progress.total(),
        set.questions().items().stream()
            .map(
                question ->
                    new PracticeProgressView.QuestionProgressView(
                        question.id(), progress.stateOf(question.id())))
            .toList(),
        progress.weak().stream()
            .map(
                missed ->
                    new PracticeProgressView.MissedQuestionView(
                        missed.questionId(), missed.misses()))
            .toList());
  }

  public static PracticeCheckView toCheckView(final AnswerVerdict verdict) {
    return new PracticeCheckView(verdict.mark(), verdict.correctChoiceIds(), verdict.answer());
  }

  public static PracticeRunView toRunView(final PracticeRun run) {
    return new PracticeRunView(
        run.clientRunId(),
        run.setId().toString(),
        run.score(),
        run.outcomes().stream()
            .map(outcome -> new PracticeOutcomeView(outcome.questionId(), outcome.known()))
            .toList(),
        run.practisedAt());
  }
}
