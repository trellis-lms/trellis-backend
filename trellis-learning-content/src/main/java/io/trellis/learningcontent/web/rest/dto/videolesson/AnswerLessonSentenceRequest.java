package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.application.videolesson.usecase.studying.AnswerLessonSentenceCommand;
import jakarta.validation.constraints.NotNull;

public record AnswerLessonSentenceRequest(
    @NotNull String clientAnswerId,
    @NotNull PracticeExerciseKind kind,
    SelfRating selfRating,
    String typed,
    Integer correctCount,
    Integer totalCount,
    Integer score) {

  public AnswerLessonSentenceCommand toCommand() {
    return new AnswerLessonSentenceCommand(
        clientAnswerId, kind, selfRating, typed, correctCount, totalCount, score);
  }
}
