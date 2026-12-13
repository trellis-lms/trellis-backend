package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;

public final class PracticeAnswerMapper {
  private PracticeAnswerMapper() {}

  public static PracticeAnswerView toPracticeAnswerView(final PracticeAnswer answer) {
    return new PracticeAnswerView(String.valueOf(answer.id()), answer.answeredAt());
  }
}
