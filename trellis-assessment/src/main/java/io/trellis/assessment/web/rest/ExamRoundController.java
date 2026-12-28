package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.attempt.usecase.HandInStoppedAttemptsUseCase;
import io.trellis.assessment.application.round.usecase.authoring.CreateRoundUseCase;
import io.trellis.assessment.application.round.usecase.authoring.UpdateRoundUseCase;
import io.trellis.assessment.application.round.usecase.commands.ArchiveRoundUseCase;
import io.trellis.assessment.application.round.usecase.commands.CancelRoundUseCase;
import io.trellis.assessment.application.round.usecase.commands.CloseRoundUseCase;
import io.trellis.assessment.application.round.usecase.commands.OpenRoundUseCase;
import io.trellis.assessment.application.round.usecase.reading.GetRoundUseCase;
import io.trellis.assessment.application.round.usecase.reading.ListRoundsQuery;
import io.trellis.assessment.application.round.usecase.reading.ListRoundsUseCase;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.web.rest.dto.rounds.CloseRoundRequest;
import io.trellis.assessment.web.rest.dto.rounds.CreateRoundRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundPage;
import io.trellis.assessment.web.rest.dto.rounds.RoundReasonRequest;
import io.trellis.assessment.web.rest.dto.rounds.UpdateRoundRequest;
import io.trellis.assessment.web.rest.mapper.RoundResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST for the rounds a teacher gives. The ETag of a round is its version; every change of an
 * existing round requires it back in {@code If-Match}.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/exam-rounds")
@RequiredArgsConstructor
class ExamRoundController {

  private final ListRoundsUseCase listRounds;
  private final GetRoundUseCase getRound;
  private final CreateRoundUseCase createRound;
  private final UpdateRoundUseCase updateRound;
  private final OpenRoundUseCase openRound;
  private final CloseRoundUseCase closeRound;
  private final CancelRoundUseCase cancelRound;
  private final HandInStoppedAttemptsUseCase handInStopped;
  private final ArchiveRoundUseCase archiveRound;

  @GetMapping
  public RoundPage listExamRounds(
      final RequestContext ctx,
      @RequestParam(required = false) final RoundState state,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final String questionSetId,
      @RequestParam(required = false) final String q,
      @RequestParam(defaultValue = "" + ListRoundsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return RoundResponseMapper.toRoundPage(
        listRounds.execute(
            ctx, new ListRoundsQuery(state, classId, questionSetId, q, first, after)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<RoundView> getExamRound(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getRound.execute(ctx, id));
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> createExamRound(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final CreateRoundRequest request) {
    final String id =
        createRound
            .execute(
                ctx,
                request.questionSetId(),
                request.settings().toSettings(),
                Boolean.TRUE.equals(request.draft()),
                idempotencyKey)
            .id();
    final RoundView created = getRound.execute(ctx, id);
    return ResponseEntity.created(URI.create("/api/exam-rounds/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> updateExamRound(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final UpdateRoundRequest request) {
    return withETag(
        updateRound.execute(
            ctx,
            id,
            AssessmentETags.expectedVersion(ifMatch),
            request.settings().toSettings(),
            request.reason()));
  }

  @PostMapping("/{id}/open")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> openExamRound(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(openRound.execute(ctx, id, AssessmentETags.expectedVersion(ifMatch)));
  }

  @PostMapping("/{id}/close")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> closeExamRound(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final CloseRoundRequest request) {
    closeRound.execute(
        ctx,
        id,
        AssessmentETags.expectedVersion(ifMatch),
        request.reason(),
        Boolean.TRUE.equals(request.confirmRunning()));
    return handedIn(ctx, id);
  }

  @PostMapping("/{id}/cancel")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> cancelExamRound(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final RoundReasonRequest request) {
    cancelRound.execute(ctx, id, AssessmentETags.expectedVersion(ifMatch), request.reason());
    return handedIn(ctx, id);
  }

  /** The round as it stands once its running papers are in; one that could not be stays counted. */
  private ResponseEntity<RoundView> handedIn(final RequestContext ctx, final String id) {
    handInStopped.execute(ctx, id);
    return withETag(getRound.execute(ctx, id));
  }

  @PostMapping("/{id}/archive")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public ResponseEntity<RoundView> archiveExamRound(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final RoundReasonRequest request) {
    return withETag(
        archiveRound.execute(ctx, id, AssessmentETags.expectedVersion(ifMatch), request.reason()));
  }

  private static ResponseEntity<RoundView> withETag(final RoundView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
