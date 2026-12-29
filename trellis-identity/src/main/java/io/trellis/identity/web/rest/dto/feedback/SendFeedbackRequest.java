package io.trellis.identity.web.rest.dto.feedback;

import io.trellis.identity.api.dto.FeedbackLimits;
import io.trellis.identity.domain.feedback.FeedbackKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Plain-text feedback and the page it was sent from. */
public record SendFeedbackRequest(
    @NotNull FeedbackKind kind,
    @NotBlank @Size(max = FeedbackLimits.MESSAGE_MAX_LENGTH) String message,
    @Size(max = FeedbackLimits.RAW_PAGE_PATH_MAX_LENGTH) String pagePath,
    @NotBlank
        @Size(max = FeedbackLimits.UI_LANGUAGE_MAX_LENGTH)
        @Pattern(regexp = FeedbackLimits.UI_LANGUAGE_PATTERN)
        String uiLanguage) {}
