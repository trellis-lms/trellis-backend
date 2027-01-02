package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** What the learner saved from one video, so the player marks it. */
public record VideoSavedView(
    @NotNull List<SavedWordView> words, @NotNull List<SavedSentenceView> sentences) {

  /**
   * One saved word, at the sentence it was saved from.
   *
   * @param meaning empty when the learner wrote none
   * @param pronunciation how the card's word is said; empty when not known
   */
  public record SavedWordView(
      @NotNull String cardId,
      @NotNull String sourceId,
      @NotNull String surface,
      @NotNull String lemma,
      @NotNull long startMs,
      @NotNull long endMs,
      @NotNull String sentence,
      @NotNull String meaning,
      @NotNull List<String> pronunciation) {}

  /**
   * One sentence card of the video.
   *
   * @param answered whether it was answered: an answered card stays when un-saved
   */
  public record SavedSentenceView(
      @NotNull String cardId,
      @NotNull long startMs,
      @NotNull long endMs,
      @NotNull String sentence,
      @NotNull String translation,
      @NotNull boolean answered) {}
}
