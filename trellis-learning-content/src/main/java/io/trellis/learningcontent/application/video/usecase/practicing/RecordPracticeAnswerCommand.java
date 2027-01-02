package io.trellis.learningcontent.application.video.usecase.practicing;

import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.video.model.TypedBlank;
import java.util.List;

/**
 * An answered exercise as the browser reports it: where the sentence is and what the learner gave,
 * never a grade. The learner is always the signed-in caller, never a value from the body.
 *
 * @param transcriptId with the segment times, the transcript line practised
 * @param reviewCardId the sentence card a review exercise was done for; its sentence is practised
 * @param sentence the text of a line only the browser holds (listening mode); self-rated kinds only
 * @param typed the dictation as typed; {@code DICTATION} only
 * @param blanks what was typed per blank, with where each lies in the sentence; {@code FILL_BLANK}
 *     only
 * @param selfRating the learner's rating of a self-rated kind; refused for a typed one
 * @param context where the exercise was done; {@code SELF_STUDY} when absent
 * @param videoTitle and {@code translation}: copied onto the sentence card a missed answer makes
 */
public record RecordPracticeAnswerCommand(
    String videoId,
    String transcriptId,
    String reviewCardId,
    String language,
    PracticeExerciseKind kind,
    Long segmentStartMs,
    Long segmentEndMs,
    String sentence,
    String typed,
    List<TypedBlank> blanks,
    SelfRating selfRating,
    PracticeContext context,
    String videoTitle,
    String translation) {
  public RecordPracticeAnswerCommand {
    blanks = blanks == null ? List.of() : List.copyOf(blanks);
    context = context == null ? PracticeContext.SELF_STUDY : context;
  }

  /** Whether the server holds the sentence, so the answer can be graded. */
  public boolean namesHeldSentence() {
    return reviewCardId != null || transcriptId != null;
  }
}
