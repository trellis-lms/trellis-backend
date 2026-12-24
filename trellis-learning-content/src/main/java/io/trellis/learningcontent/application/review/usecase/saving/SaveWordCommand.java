package io.trellis.learningcontent.application.review.usecase.saving;

import io.trellis.learningcontent.domain.review.model.PartOfSpeech;
import java.util.List;

/**
 * A word saved from a sentence of a video.
 *
 * @param meaning may be empty; a card with no meaning yet takes the next save's
 */
public record SaveWordCommand(
    String surface,
    String meaning,
    String language,
    PartOfSpeech partOfSpeech,
    List<String> pronunciation,
    SentenceSource source) {

  /** The sentence the word was met in. */
  public record SentenceSource(
      String videoId, String transcriptId, Long startMs, Long endMs, String sentence) {}
}
