package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.application.video.view.PracticeSentenceCardView;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;

public final class PracticeAnswerMapper {
  private PracticeAnswerMapper() {}

  /**
   * @param card the sentence card the answer made or found, or null
   */
  public static PracticeAnswerView toPracticeAnswerView(
      final PracticeAnswer answer, final ReviewCard card, final boolean created) {
    return new PracticeAnswerView(
        String.valueOf(answer.id()),
        answer.answeredAt(),
        answer.outcome(),
        card == null ? null : new PracticeSentenceCardView(String.valueOf(card.id()), created));
  }
}
