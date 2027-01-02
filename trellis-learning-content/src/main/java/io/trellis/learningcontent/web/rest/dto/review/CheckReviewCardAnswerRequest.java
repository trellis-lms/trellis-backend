package io.trellis.learningcontent.web.rest.dto.review;

import jakarta.validation.constraints.NotNull;

/** What the learner typed for a card. */
public record CheckReviewCardAnswerRequest(@NotNull String typed) {}
