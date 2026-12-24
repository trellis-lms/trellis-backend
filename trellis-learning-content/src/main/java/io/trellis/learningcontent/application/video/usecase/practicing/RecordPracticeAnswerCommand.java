package io.trellis.learningcontent.application.video.usecase.practicing;

import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import java.util.List;

/**
 * An answered exercise as the browser reports it; the learner is always the signed-in caller, never
 * a value from the body.
 *
 * @param selfRating the learner's rating of a self-rated kind; refused for a typed one
 * @param context where the exercise was done; {@code SELF_STUDY} when absent
 * @param videoTitle and {@code translation}: copied onto the sentence card a missed answer makes
 */
public record RecordPracticeAnswerCommand(
    String videoId,
    String transcriptId,
    String language,
    PracticeExerciseKind kind,
    Long segmentStartMs,
    Long segmentEndMs,
    String sentence,
    List<String> answers,
    Integer correctCount,
    Integer totalCount,
    Integer score,
    SelfRating selfRating,
    PracticeContext context,
    String videoTitle,
    String translation) {
  public RecordPracticeAnswerCommand {
    answers = answers == null ? List.of() : List.copyOf(answers);
    context = context == null ? PracticeContext.SELF_STUDY : context;
  }
}
