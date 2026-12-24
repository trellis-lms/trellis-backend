package io.trellis.learningcontent.application.review.usecase.managing;

import io.trellis.learningcontent.domain.review.model.CardAction;
import java.util.List;

/** One action on up to 200 of the learner's cards, from the word list. */
public record ApplyCardActionCommand(List<String> cardIds, CardAction action) {}
