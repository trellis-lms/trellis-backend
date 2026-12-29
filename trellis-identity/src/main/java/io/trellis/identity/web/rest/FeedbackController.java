package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.feedback.SendFeedbackCommand;
import io.trellis.identity.application.usecase.feedback.SendFeedbackUseCase;
import io.trellis.identity.domain.feedback.PagePath;
import io.trellis.identity.web.rest.dto.feedback.FeedbackReceiptView;
import io.trellis.identity.web.rest.dto.feedback.SendFeedbackRequest;
import io.trellis.identity.web.rest.mapper.FeedbackResponseMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Feedback from inside the app. */
@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
class FeedbackController {
  private final SendFeedbackUseCase sendFeedback;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = IdentityRateLimitPolicies.FEEDBACK_SEND)
  public FeedbackReceiptView sendFeedback(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @Valid @RequestBody final SendFeedbackRequest request) {
    final SendFeedbackCommand command =
        new SendFeedbackCommand(
            request.kind(),
            request.message(),
            PagePath.withoutQueryAndFragment(request.pagePath()),
            request.uiLanguage());
    return FeedbackResponseMapper.toFeedbackReceiptView(
        sendFeedback.execute(ctx, command, idempotencyKey));
  }
}
