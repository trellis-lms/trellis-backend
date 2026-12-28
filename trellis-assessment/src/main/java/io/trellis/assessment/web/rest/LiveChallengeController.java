package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.LiveChallengeState;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.livechallenge.usecase.authoring.CreateLiveChallengeCommand;
import io.trellis.assessment.application.livechallenge.usecase.authoring.CreateLiveChallengeUseCase;
import io.trellis.assessment.application.livechallenge.usecase.connecting.IssueLiveTicketUseCase;
import io.trellis.assessment.application.livechallenge.usecase.reading.GetLiveChallengeUseCase;
import io.trellis.assessment.application.livechallenge.usecase.reading.ListLiveChallengesQuery;
import io.trellis.assessment.application.livechallenge.usecase.reading.ListLiveChallengesUseCase;
import io.trellis.assessment.application.livechallenge.view.CreatedLiveChallengeView;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeView;
import io.trellis.assessment.application.livechallenge.view.LiveTicketView;
import io.trellis.assessment.web.rest.dto.live.CreateLiveChallengeRequest;
import io.trellis.assessment.web.rest.dto.live.LiveChallengePage;
import io.trellis.assessment.web.rest.mapper.LiveChallengeResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The stored side of live challenges. A running room is driven over its WebSocket (ADR 0023); the
 * ticket here is how a person gets on it.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/live-challenges")
@RequiredArgsConstructor
class LiveChallengeController {

  private final CreateLiveChallengeUseCase createChallenge;
  private final ListLiveChallengesUseCase listChallenges;
  private final GetLiveChallengeUseCase getChallenge;
  private final IssueLiveTicketUseCase issueTicket;

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.LIVE_WRITE)
  public ResponseEntity<CreatedLiveChallengeView> createLiveChallenge(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final CreateLiveChallengeRequest request) {
    final CreatedLiveChallengeView created =
        createChallenge.execute(
            ctx,
            new CreateLiveChallengeCommand(
                request.classId(),
                request.examId(),
                LiveChallengeResponseMapper.toRules(request.settings()),
                Boolean.TRUE.equals(request.confirmExamInUse())),
            idempotencyKey);
    return ResponseEntity.created(URI.create("/api/live-challenges/" + created.id())).body(created);
  }

  @GetMapping
  public LiveChallengePage listLiveChallenges(
      final RequestContext ctx,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final LiveChallengeState state,
      @RequestParam(defaultValue = "" + ListLiveChallengesQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return LiveChallengeResponseMapper.toLiveChallengePage(
        listChallenges.execute(ctx, new ListLiveChallengesQuery(classId, state, first, after)));
  }

  @GetMapping("/{id}")
  public LiveChallengeView getLiveChallenge(
      final RequestContext ctx, @PathVariable final String id) {
    return getChallenge.execute(ctx, id);
  }

  @PostMapping("/{id}/tickets")
  @RateLimited(policy = AssessmentRateLimitPolicies.LIVE_TICKET)
  public LiveTicketView issueLiveChallengeTicket(
      final RequestContext ctx, @PathVariable final String id) {
    return issueTicket.execute(ctx, id);
  }
}
