package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.attempt.view.AnswerResultsView;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.attempt.view.LeaveStateView;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.application.link.usecase.CreateGuestUseCase;
import io.trellis.assessment.application.link.usecase.GetGuestAttemptResultUseCase;
import io.trellis.assessment.application.link.usecase.GetGuestAttemptUseCase;
import io.trellis.assessment.application.link.usecase.GetGuestExamLinkUseCase;
import io.trellis.assessment.application.link.usecase.GetGuestPictureUseCase;
import io.trellis.assessment.application.link.usecase.HandInGuestAttemptUseCase;
import io.trellis.assessment.application.link.usecase.RecordGuestLeavesUseCase;
import io.trellis.assessment.application.link.usecase.SaveGuestAnswersUseCase;
import io.trellis.assessment.application.link.usecase.StartGuestAttemptUseCase;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.application.link.view.GuestKeyView;
import io.trellis.assessment.application.link.view.PictureLinkView;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.web.rest.dto.attempts.AnswerRequest;
import io.trellis.assessment.web.rest.dto.attempts.LeaveRequest;
import io.trellis.assessment.web.rest.dto.link.CreateGuestRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.context.ClientUserAgent;
import io.trellis.platform.web.security.ClientAddress;
import io.trellis.platform.web.security.PublicEndpoint;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST for a guest, who has no account: every route is public and reaches only what the code and
 * the guest's key open. The key travels in a header, never in an address.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@PublicEndpoint
@RequestMapping("/api/guest/exam-links/{code}")
@RequiredArgsConstructor
class GuestExamLinkController {
  private static final String KEY = "X-Trellis-Guest-Key";

  /** Attempt writes are counted per guest; without a key there is only the address to count. */
  private static final String GUEST = "#key == null || #key.isBlank() ? #address.value() : #key";

  private static final String ADDRESS = "#address.value()";

  private final GetGuestExamLinkUseCase getGuestExamLink;
  private final CreateGuestUseCase createGuest;
  private final StartGuestAttemptUseCase startGuestAttempt;
  private final GetGuestAttemptUseCase getGuestAttempt;
  private final SaveGuestAnswersUseCase saveGuestAnswers;
  private final HandInGuestAttemptUseCase handInGuestAttempt;
  private final RecordGuestLeavesUseCase recordGuestLeaves;
  private final GetGuestAttemptResultUseCase getGuestAttemptResult;
  private final GetGuestPictureUseCase getGuestPicture;

  @GetMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.LINK_LOOKUP, key = ADDRESS)
  public ExamLinkView getGuestExamLink(
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      final ClientAddress address) {
    return getGuestExamLink.execute(code, key);
  }

  @PostMapping("/guests")
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = AssessmentRateLimitPolicies.GUEST_CREATE, key = ADDRESS)
  public GuestKeyView createGuest(
      @PathVariable final String code,
      @RequestBody final CreateGuestRequest guest,
      final ClientAddress address) {
    return createGuest.execute(code, guest.name(), guest.email());
  }

  @PostMapping("/attempts")
  @RateLimited(policy = AssessmentRateLimitPolicies.GUEST_WRITE, key = GUEST)
  public AttemptView startGuestAttempt(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    final String id =
        startGuestAttempt
            .execute(ctx, code, key, new AttemptClient(address.value(), userAgent.value()), device)
            .id();
    return getGuestAttempt.execute(ctx, code, key, id, device);
  }

  @GetMapping("/attempts/{attemptId}")
  public AttemptView getGuestAttempt(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return getGuestAttempt.execute(ctx, code, key, attemptId, device);
  }

  @GetMapping("/attempts/{attemptId}/result")
  public AttemptResultView getGuestAttemptResult(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId) {
    return getGuestAttemptResult.execute(ctx, code, key, attemptId);
  }

  @GetMapping("/attempts/{attemptId}/pictures/{mediaId}")
  public PictureLinkView getGuestPicture(
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId,
      @PathVariable final String mediaId) {
    return getGuestPicture.execute(code, key, attemptId, mediaId);
  }

  @PutMapping("/attempts/{attemptId}/answers")
  @RateLimited(policy = AssessmentRateLimitPolicies.GUEST_WRITE, key = GUEST)
  public AnswerResultsView saveGuestAnswers(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId,
      @RequestBody final List<AnswerRequest> answers,
      final ClientAddress address,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return saveGuestAnswers.execute(
        ctx, code, key, attemptId, AnswerRequest.changes(answers), device);
  }

  @PostMapping("/attempts/{attemptId}/hand-in")
  @RateLimited(policy = AssessmentRateLimitPolicies.GUEST_WRITE, key = GUEST)
  public AttemptReceiptView handInGuestAttempt(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId,
      @RequestBody(required = false) final List<AnswerRequest> answers,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return handInGuestAttempt.execute(
        ctx,
        code,
        key,
        attemptId,
        AnswerRequest.changes(answers),
        new AttemptClient(address.value(), userAgent.value()),
        device);
  }

  @PostMapping("/attempts/{attemptId}/leaves")
  @RateLimited(policy = AssessmentRateLimitPolicies.GUEST_WRITE, key = GUEST)
  public LeaveStateView recordGuestLeaves(
      final RequestContext ctx,
      @PathVariable final String code,
      @RequestHeader(name = KEY, required = false) final String key,
      @PathVariable final String attemptId,
      @RequestBody final List<LeaveRequest> leaves,
      final ClientAddress address,
      final ClientUserAgent userAgent,
      @RequestHeader(name = HttpHeaderNames.EXAM_DEVICE, required = false) final String device) {
    return recordGuestLeaves.execute(
        ctx,
        code,
        key,
        attemptId,
        LeaveRequest.reports(leaves),
        new AttemptClient(address.value(), userAgent.value()),
        device);
  }
}
