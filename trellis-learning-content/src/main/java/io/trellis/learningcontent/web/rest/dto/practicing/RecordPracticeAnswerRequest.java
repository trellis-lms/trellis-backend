package io.trellis.learningcontent.web.rest.dto.practicing;

import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.domain.video.model.TypedBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Body of an answered exercise; shape only, the rules are the application layer's. It says where
 * the sentence is and what the learner gave; the server grades it.
 */
public record RecordPracticeAnswerRequest(
    @NotNull String videoId,
    String transcriptId,
    String reviewCardId,
    @NotNull String language,
    @NotNull PracticeExerciseKind kind,
    @NotNull Long segmentStartMs,
    @NotNull Long segmentEndMs,
    String sentence,
    String typed,
    List<@Valid TypedBlankRequest> blanks,
    SelfRating selfRating,
    PracticeContext context,
    String videoTitle,
    String translation) {

  public RecordPracticeAnswerCommand toCommand() {
    return new RecordPracticeAnswerCommand(
        videoId,
        transcriptId,
        reviewCardId,
        language,
        kind,
        segmentStartMs,
        segmentEndMs,
        sentence,
        typed,
        blanks == null ? List.of() : blanks.stream().map(TypedBlankRequest::toBlank).toList(),
        selfRating,
        context,
        videoTitle,
        translation);
  }

  /**
   * One blank of a fill-in: {@code [start, end)} of the sentence in UTF-16 units, as the page hid
   * it.
   */
  public record TypedBlankRequest(
      @NotNull Integer start, @NotNull Integer end, @NotNull String typed) {
    TypedBlank toBlank() {
      return new TypedBlank(start, end, typed);
    }
  }
}
