package io.trellis.assessment.domain.selfstudy.policy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.domain.grading.model.AnswerVerdict;
import io.trellis.assessment.domain.grading.policy.RaceScoring;
import io.trellis.assessment.domain.grading.policy.StatementMarking;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import io.trellis.assessment.domain.selfstudy.model.PracticeRunAnswer;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Marks practice of a set by the mock exam's rules, and scores a race. */
public final class PracticeRunMarking {
  private PracticeRunMarking() {}

  /** Empty when the reply names a statement the question does not have. */
  public static Optional<AnswerVerdict> verdict(
      final MockQuestion question, final PracticeReply reply) {
    if (question.kind() == MistakeKind.STATEMENTS && reply.statementId() != null) {
      return question.choices().stream()
          .filter(choice -> choice.id().equals(reply.statementId()))
          .findFirst()
          .map(choice -> StatementMarking.mark(choice.correct(), reply.choiceIds()));
    }
    final MockMark mark =
        MockExamMarking.mark(
            question,
            new MockAnswer(
                reply.questionId(),
                reply.choiceIds(),
                statements(question, reply.choiceIds()),
                reply.typed()));
    return Optional.of(
        new AnswerVerdict(
            mark,
            question.choices().stream()
                .filter(MockQuestion.Choice::correct)
                .map(MockQuestion.Choice::id)
                .toList(),
            question.answer()));
  }

  /**
   * Empty when there is nothing to record: a self-check without a verdict, or a statement the
   * question does not have. A keyed question nothing was given to is a miss. A flashcard run is the
   * learner's own verdict on every question.
   */
  public static Optional<PracticeRunAnswer> grade(
      final PracticeRunMode mode, final MockQuestion question, final PracticeReply reply) {
    if (mode == PracticeRunMode.FLASHCARD) {
      return recorded(reply, MockMark.SELF_CHECK);
    }
    return verdict(question, reply).flatMap(verdict -> recorded(reply, verdict.mark()));
  }

  private static Optional<PracticeRunAnswer> recorded(
      final PracticeReply reply, final MockMark mark) {
    final boolean selfCheck = mark == MockMark.SELF_CHECK;
    if (selfCheck && reply.isKnown() == null) {
      return Optional.empty();
    }
    return Optional.of(
        new PracticeRunAnswer(
            reply.questionId(),
            reply.statementId(),
            reply.choiceIds(),
            reply.typed(),
            mark,
            selfCheck ? reply.isKnown() : mark == MockMark.CORRECT));
  }

  /**
   * The statements of a question answered apart that the run never reached, each a miss: the
   * question is known only when every statement was answered right.
   */
  public static List<PracticeRunAnswer> unanswered(
      final MockQuestion question, final List<PracticeRunAnswer> answers) {
    final Set<String> answered =
        answers.stream()
            .filter(answer -> answer.questionId().equals(question.id()))
            .map(PracticeRunAnswer::statementId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (answered.isEmpty()) {
      return List.of();
    }
    return question.choices().stream()
        .filter(choice -> !answered.contains(choice.id()))
        .map(
            choice ->
                new PracticeRunAnswer(
                    question.id(), choice.id(), List.of(), null, MockMark.WRONG, false))
        .toList();
  }

  /** Only a race is scored, otherwise null. */
  public static Integer score(final PracticeRunMode mode, final List<PracticeRunAnswer> answers) {
    if (mode != PracticeRunMode.RACE) {
      return null;
    }
    return RaceScoring.score(answers.stream().map(PracticeRunAnswer::known).toList());
  }

  /** A true/false group is answered by choosing the statements that are true. */
  private static List<MockAnswer.Statement> statements(
      final MockQuestion question, final List<String> choiceIds) {
    if (question.kind() != MistakeKind.STATEMENTS || choiceIds == null) {
      return List.of();
    }
    return question.choices().stream()
        .map(choice -> new MockAnswer.Statement(choice.id(), choiceIds.contains(choice.id())))
        .toList();
  }
}
