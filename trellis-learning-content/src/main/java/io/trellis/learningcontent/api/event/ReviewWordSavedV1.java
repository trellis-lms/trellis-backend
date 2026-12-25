package io.trellis.learningcontent.api.event;

import java.time.Instant;

/**
 * Payload of {@code review.word-saved} v1. Must match {@code
 * contracts/events/review.word-saved/v1.schema.json} field for field; change the schema first, and
 * make a breaking change a new version. It carries everything the worker sorts by, so the worker
 * reads nothing back and answers through {@code PUT /api/review/cards/{cardId}/topic-result}.
 *
 * @param cardId decimal Long id of the word card
 * @param language the language of the word
 * @param meaning as the learner saved it; empty when there is none yet
 * @param sentence the sentence the word was met in
 */
public record ReviewWordSavedV1(
    String cardId,
    String language,
    String surface,
    String lemma,
    String meaning,
    String sentence,
    Instant savedAt) {
  public static final String EVENT_TYPE = "review.word-saved";
  public static final int EVENT_VERSION = 1;
}
