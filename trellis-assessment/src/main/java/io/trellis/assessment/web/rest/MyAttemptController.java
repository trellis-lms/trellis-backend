package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.attempt.usecase.GetAttemptUseCase;
import io.trellis.assessment.application.attempt.usecase.HandInAttemptUseCase;
import io.trellis.assessment.application.attempt.usecase.RecordLeavesUseCase;
import io.trellis.assessment.application.attempt.usecase.SaveAnswersUseCase;
import io.trellis.assessment.application.attempt.usecase.StartAttemptUseCase;
import io.trellis.assessment.application.attempt.view.AnswerResultsView;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.attempt.view.LeaveStateView;
import io.trellis.assessment.application.grading.usecase.GetAttemptResultUseCase;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.web.rest.dto.attempts.AnswerRequest;
import io.trellis.assessment.web.rest.dto.attempts.LeaveRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.context.ClientUserAgent;
import io.trellis.platform.web.security.ClientAddress;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for a student taking their own exams. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
class MyAttemptController {
  private final StartAttemptUseCase startAttempt;
  private final GetAttemptUseCase getAttempt;
  private final GetAttemptResultUseCase getAttemptResult;
  private final SaveAnswersUseCase saveAnswers;
  private final HandInAttemptUseCase handInAttempt;
  private final RecordLeavesUseCase recordLeaves;

  @PostMapping("/assignments/{roundId}/attempts")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public AttemptView startMyAttempt(
      final RequestContext ctx,
      @PathVariable final String roundId,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    final String id =
        startAttempt
            .execute(
                ctx,
                roundId,
                idempotencyKey,
                new AttemptClient(address.value(), userAgent.value()),
                device)
            .id();
    return getAttempt.execute(ctx, id, device);
  }

  @GetMapping("/attempts/{attemptId}")
  public AttemptView getMyAttempt(
      final RequestContext ctx,
      @PathVariable final String attemptId,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return getAttempt.execute(ctx, attemptId, device);
  }

  @GetMapping("/attempts/{attemptId}/result")
  public AttemptResultView getMyAttemptResult(
      final RequestContext ctx, @PathVariable final String attemptId) {
    return getAttemptResult.execute(ctx, attemptId);
  }

  @PutMapping("/attempts/{attemptId}/answers")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public AnswerResultsView saveMyAnswers(
      final RequestContext ctx,
      @PathVariable final String attemptId,
      @RequestBody final List<AnswerRequest> answers,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return saveAnswers.execute(ctx, attemptId, AnswerRequest.changes(answers), device);
  }

  @PostMapping("/attempts/{attemptId}/hand-in")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public AttemptReceiptView handInMyAttempt(
      final RequestContext ctx,
      @PathVariable final String attemptId,
      @RequestBody(required = false) final List<AnswerRequest> answers,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return handInAttempt.execute(
        ctx,
        attemptId,
        AnswerRequest.changes(answers),
        new AttemptClient(address.value(), userAgent.value()),
        device);
  }

  @PostMapping("/attempts/{attemptId}/leaves")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public LeaveStateView recordMyLeaves(
      final RequestContext ctx,
      @PathVariable final String attemptId,
      @RequestBody final List<LeaveRequest> leaves,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return recordLeaves.execute(
        ctx,
        attemptId,
        LeaveRequest.reports(leaves),
        new AttemptClient(address.value(), userAgent.value()),
        device);
  }
}
