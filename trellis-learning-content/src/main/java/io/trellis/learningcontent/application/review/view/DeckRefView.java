package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.DeckKind;
import jakarta.validation.constraints.NotNull;

/**
 * The deck a card sits in: {@code own} for words, {@code video-<videoId>} for a video's sentence
 * cards, {@code lesson-<lessonId>} for words saved from a teacher's video lesson.
 *
 * @param title the video or lesson title; null for the learner's own deck
 */
public record DeckRefView(@NotNull String id, @NotNull DeckKind kind, String title) {}
