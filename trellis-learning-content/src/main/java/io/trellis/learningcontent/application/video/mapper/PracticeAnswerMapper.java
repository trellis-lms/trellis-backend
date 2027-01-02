package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.application.video.view.PracticeGradingView;
import io.trellis.learningcontent.application.video.view.PracticeSentenceCardView;
import io.trellis.learningcontent.domain.answer.model.DictationResult;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.PracticeGrade;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;

public final class PracticeAnswerMapper {
  private PracticeAnswerMapper() {}

  /**
   * @param grade how the server graded the answer
   * @param card the sentence card the answer made or found, or null
   */
  public static PracticeAnswerView toPracticeAnswerView(
      final PracticeAnswer answer,
      final PracticeGrade grade,
      final ReviewCard card,
      final boolean created) {
    return new PracticeAnswerView(
        String.valueOf(answer.id()),
        answer.answeredAt(),
        answer.outcome(),
        card == null ? null : new PracticeSentenceCardView(String.valueOf(card.id()), created),
        toGradingView(answer.outcome(), grade));
  }

  public static PracticeGradingView toGradingView(
      final PracticeOutcome outcome, final PracticeGrade grade) {
    final DictationResult dictation = grade.dictation();
    return new PracticeGradingView(
        outcome,
        grade.score(),
        grade.correctCount(),
        grade.totalCount(),
        dictation == null
            ? null
            : new PracticeGradingView.DictationView(
                dictation.tokens().stream()
                    .map(token -> new PracticeGradingView.TokenView(token.text(), token.state()))
                    .toList(),
                dictation.accuracy()),
        grade.blanks().stream()
            .map(
                blank ->
                    new PracticeGradingView.BlankView(
                        blank.position(), blank.expected(), blank.correct(), blank.accentSlip()))
            .toList());
  }
}
