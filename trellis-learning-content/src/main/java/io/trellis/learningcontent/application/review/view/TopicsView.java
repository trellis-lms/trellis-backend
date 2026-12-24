package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The learner's words by topic; a topic with no word is left out.
 *
 * @param unsorted words not in a topic yet
 */
public record TopicsView(@NotNull List<TopicView> topics, @NotNull int unsorted) {}
