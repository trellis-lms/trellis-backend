package io.trellis.learningcontent.application.review.usecase.sorting;

import io.trellis.learningcontent.domain.review.model.WordTopic;
import java.util.List;

/**
 * The automatic sorting's answer for one word card.
 *
 * @param topic null when the word was not clear enough
 * @param suggestions likely topics of an unclear word; empty when a topic is given
 */
public record RecordWordTopicCommand(WordTopic topic, List<WordTopic> suggestions) {}
