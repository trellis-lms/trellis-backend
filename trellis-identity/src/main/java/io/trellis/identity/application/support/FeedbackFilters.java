package io.trellis.identity.application.support;

import io.trellis.common.validation.FilterValues;
import io.trellis.identity.api.dto.FeedbackLimits;
import io.trellis.identity.api.dto.FeedbackParams;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.FeedbackFilter;
import io.trellis.identity.application.usecase.feedback.ListFeedbackQuery;
import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import org.springframework.stereotype.Component;

/** Turns the text of a feedback-list request into a filter, or one 400 naming every bad one. */
@Component
public class FeedbackFilters {
  public FeedbackFilter of(final ListFeedbackQuery query) {
    final FilterValues values = new FilterValues();
    final String search = values.text(FeedbackParams.SEARCH, query.q());
    if (search != null && search.length() > FeedbackLimits.SEARCH_MAX_LENGTH) {
      values.reject(
          FeedbackParams.SEARCH,
          IdentityMessages.FEEDBACK_SEARCH_TOO_LONG.formatted(FeedbackLimits.SEARCH_MAX_LENGTH));
    }
    final FeedbackKind kind = values.oneOf(FeedbackParams.KIND, query.kind(), FeedbackKind.class);
    final FeedbackState state =
        values.oneOf(FeedbackParams.STATE, query.state(), FeedbackState.class);
    values.throwIfAny();

    return new FeedbackFilter(search, kind, state);
  }
}
