package io.trellis.learningcontent.application.review.usecase.studying;

import io.trellis.learningcontent.domain.review.model.WordTopic;

/**
 * Narrows the queue; every null part matches all.
 *
 * @param deck {@code own} or {@code video-<videoId>}
 * @param extraNew "learn more new words": one more batch of new cards beyond today's limit
 */
public record ReviewQueueQuery(String deck, WordTopic topic, String language, boolean extraNew) {}
