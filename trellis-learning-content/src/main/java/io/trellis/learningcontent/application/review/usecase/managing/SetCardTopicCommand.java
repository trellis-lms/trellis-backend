package io.trellis.learningcontent.application.review.usecase.managing;

import io.trellis.learningcontent.domain.review.model.WordTopic;
import java.util.List;

/**
 * The learner's topic for some of their words.
 *
 * @param topic null for "no topic", which is a choice too and is kept
 */
public record SetCardTopicCommand(List<String> cardIds, WordTopic topic) {}
