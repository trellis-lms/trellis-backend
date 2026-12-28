package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.link.usecase.GetRoundLinkUseCase;
import io.trellis.assessment.application.link.usecase.ReplaceRoundLinkUseCase;
import io.trellis.assessment.application.link.usecase.SwitchRoundLinkUseCase;
import io.trellis.assessment.application.link.view.RoundLinkView;
import io.trellis.assessment.web.rest.dto.rounds.RoundLinkRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for the public link of a round, for its teacher. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/exam-rounds/{id}/link")
@RequiredArgsConstructor
class ExamRoundLinkController {
  private final GetRoundLinkUseCase getLink;
  private final SwitchRoundLinkUseCase switchLink;
  private final ReplaceRoundLinkUseCase replaceLink;

  @GetMapping
  public RoundLinkView getExamRoundLink(final RequestContext ctx, @PathVariable final String id) {
    return getLink.execute(ctx, id);
  }

  @PutMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundLinkView switchExamRoundLink(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundLinkRequest request) {
    return switchLink.execute(ctx, id, request.enabled());
  }

  @PostMapping("/replacement")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundLinkView replaceExamRoundLink(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey) {
    return replaceLink.execute(ctx, id, idempotencyKey);
  }
}
