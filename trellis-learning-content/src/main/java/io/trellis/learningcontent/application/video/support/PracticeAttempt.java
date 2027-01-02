package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.video.model.TypedBlank;
import java.util.List;

/**
 * One exercise to grade and keep, wherever it was done.
 *
 * @param typed the dictation as typed; null for other kinds
 * @param blanks what was typed per blank of a fill-in; empty for other kinds
 * @param selfRating for the self-rated kinds only
 * @param videoTitle and {@code translation}: copied onto the sentence card a missed answer makes
 */
public record PracticeAttempt(
    PracticeSentence sentence,
    PracticeExerciseKind kind,
    String typed,
    List<TypedBlank> blanks,
    SelfRating selfRating,
    PracticeContext context,
    String videoTitle,
    String translation) {
  public PracticeAttempt {
    blanks = blanks == null ? List.of() : List.copyOf(blanks);
  }
}
