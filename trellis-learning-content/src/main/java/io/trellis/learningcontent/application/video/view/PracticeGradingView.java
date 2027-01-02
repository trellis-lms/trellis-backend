package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.domain.answer.model.TokenState;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * How the server graded an exercise, for the page to show.
 *
 * @param outcome how the answer went
 * @param score 0..100
 * @param dictation the words of the sentence and how each went; null for other kinds
 * @param blanks each blank of a fill-in with the words the sentence has there; empty for other
 *     kinds
 */
public record PracticeGradingView(
    @NotNull PracticeOutcome outcome,
    @NotNull int score,
    @NotNull int correctCount,
    @NotNull int totalCount,
    DictationView dictation,
    @NotNull List<BlankView> blanks) {

  /**
   * @param accuracy 0..100
   */
  public record DictationView(@NotNull List<TokenView> tokens, @NotNull int accuracy) {}

  /**
   * @param text the word as the sentence writes it, or as the learner typed an extra one
   */
  public record TokenView(@NotNull String text, @NotNull TokenState state) {}

  /**
   * @param position the blank's place among the answer's blanks, from 0
   * @param expected the words the sentence has there
   * @param accentSlip wrong only by its accents
   */
  public record BlankView(
      @NotNull int position,
      @NotNull String expected,
      @NotNull boolean correct,
      @NotNull boolean accentSlip) {}
}
