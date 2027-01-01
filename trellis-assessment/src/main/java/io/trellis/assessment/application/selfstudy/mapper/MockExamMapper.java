package io.trellis.assessment.application.selfstudy.mapper;

import io.trellis.assessment.application.selfstudy.view.MockExamListItemView;
import io.trellis.assessment.application.selfstudy.view.MockExamView;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.policy.MockExamMarking;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class MockExamMapper {
  private MockExamMapper() {}

  /** {@code now} is the server's time, which the time left is counted from. */
  public static MockExamView toMockExamView(final MockExam exam, final Instant now) {
    final boolean open = exam.isOpen();
    final Map<String, MockAnswer> answers = MockExamMarking.byQuestion(exam.answers());
    return new MockExamView(
        exam.id().toString(),
        exam.setId().toString(),
        exam.startedAt(),
        exam.deadlineAt(),
        exam.submittedAt(),
        open && exam.deadlineAt() != null
            ? Math.max(0, Duration.between(now, exam.deadlineAt()).toSeconds())
            : null,
        exam.settings().timeLimitMinutes(),
        open ? null : exam.score().points(),
        open ? null : exam.score().right(),
        open ? null : exam.score().marked(),
        exam.questions().stream()
            .map(question -> toQuestionView(question, answers.get(question.id()), open))
            .toList(),
        exam.answers().stream().map(MockExamMapper::toAnswerView).toList());
  }

  public static MockExamListItemView toListItemView(final MockExam exam) {
    final boolean open = exam.isOpen();
    return new MockExamListItemView(
        exam.id().toString(),
        exam.startedAt(),
        exam.submittedAt(),
        exam.questions().size(),
        open ? null : exam.score().points(),
        open ? null : exam.score().right(),
        open ? null : exam.score().marked());
  }

  private static MockExamView.MockQuestionView toQuestionView(
      final MockQuestion question, final MockAnswer answer, final boolean open) {
    final List<MockExamView.MockChoiceView> choices =
        question.choices().stream()
            .map(
                choice ->
                    new MockExamView.MockChoiceView(
                        choice.id(), choice.text(), open ? null : choice.correct()))
            .toList();
    return new MockExamView.MockQuestionView(
        question.id(),
        question.kind(),
        question.prompt(),
        choices,
        open ? null : question.answer(),
        open ? null : question.explanation(),
        open ? null : MockExamMarking.mark(question, answer));
  }

  private static MockExamView.MockAnswerView toAnswerView(final MockAnswer answer) {
    return new MockExamView.MockAnswerView(
        answer.questionId(),
        answer.choiceIds(),
        answer.statements().stream()
            .map(
                statement ->
                    new MockExamView.MockStatementView(statement.choiceId(), statement.value()))
            .toList(),
        answer.text());
  }
}
