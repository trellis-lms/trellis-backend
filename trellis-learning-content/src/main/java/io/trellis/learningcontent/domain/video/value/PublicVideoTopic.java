package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.domain.review.model.WordTopic;

/**
 * The topics the public list is grouped and narrowed by: every word topic, and {@link #OTHER} for
 * the videos the sorting worker gave none, so that no listed video is left out of the groups.
 */
public enum PublicVideoTopic {
  FEELINGS,
  CHARACTER,
  PEOPLE,
  HOME,
  FOOD,
  CLOTHES,
  HEALTH,
  SCHOOL,
  WORK,
  MONEY,
  TRAVEL,
  NATURE,
  ANIMALS,
  ARTS,
  SPORTS,
  TECHNOLOGY,
  LAW,
  CULTURE,
  OTHER;

  /** The group a video with this word topic is in; null is a video without one. */
  public static PublicVideoTopic of(final WordTopic topic) {
    return topic == null ? OTHER : valueOf(topic.name());
  }
}
