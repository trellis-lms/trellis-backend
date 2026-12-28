package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.attempt.usecase.GetAttemptUseCase;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.link.usecase.GetExamLinkUseCase;
import io.trellis.assessment.application.link.usecase.StartLinkAttemptUseCase;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.context.ClientUserAgent;
import io.trellis.platform.web.security.ClientAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for a signed-in person who opened a round's link. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/exam-links/{code}")
@RequiredArgsConstructor
class MyExamLinkController {
  private final GetExamLinkUseCase getLink;
  private final StartLinkAttemptUseCase startAttempt;
  private final GetAttemptUseCase getAttempt;

  @GetMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.LINK_LOOKUP, key = "#address.value()")
  public ExamLinkView getMyExamLink(
      final RequestContext ctx, @PathVariable final String code, final ClientAddress address) {
    return getLink.execute(ctx, code);
  }

  @PostMapping("/attempts")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public AttemptView startMyLinkAttempt(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    final String id =
        startAttempt
            .execute(
                ctx,
                code,
                idempotencyKey,
                new AttemptClient(address.value(), userAgent.value()),
                device)
            .id();
    return getAttempt.execute(ctx, id, device);
  }
}
