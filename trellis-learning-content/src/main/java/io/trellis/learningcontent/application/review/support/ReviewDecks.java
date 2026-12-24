package io.trellis.learningcontent.application.review.support;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;

/** Reads the {@code deck} filter of the queue and the list: {@code own} or {@code video-<id>}. */
public final class ReviewDecks {
  private static final String FIELD_DECK = "deck";

  private ReviewDecks() {}

  public static CardFilter filterOf(
      final String deck, final WordTopic topic, final String language) {
    if (deck == null || deck.isBlank()) {
      return new CardFilter(null, null, topic, language);
    }
    if (ReviewCardMapper.OWN_DECK_ID.equals(deck)) {
      return new CardFilter(DeckKind.OWN, null, topic, language);
    }
    final String videoId =
        deck.startsWith(ReviewCardMapper.VIDEO_DECK_PREFIX)
            ? deck.substring(ReviewCardMapper.VIDEO_DECK_PREFIX.length())
            : "";
    final Violations violations = new Violations();
    violations.check(
        YoutubeVideoId.isValid(videoId),
        FIELD_DECK,
        VideoValidationCodes.INVALID,
        "deck must be own or video-<videoId>");
    violations.throwIfAny();
    return new CardFilter(DeckKind.VIDEO, videoId, topic, language);
  }
}
