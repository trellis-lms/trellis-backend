package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.selfstudy.usecase.authoring.CreatePracticeSetUseCase;
import io.trellis.assessment.application.selfstudy.usecase.authoring.DeletePracticeSetUseCase;
import io.trellis.assessment.application.selfstudy.usecase.authoring.UpdatePracticeSetUseCase;
import io.trellis.assessment.application.selfstudy.usecase.practising.CheckPracticeAnswerUseCase;
import io.trellis.assessment.application.selfstudy.usecase.practising.RecordPracticeRunUseCase;
import io.trellis.assessment.application.selfstudy.usecase.reading.GetPracticeProgressUseCase;
import io.trellis.assessment.application.selfstudy.usecase.reading.GetPracticeSetUseCase;
import io.trellis.assessment.application.selfstudy.usecase.reading.GetPracticeSummaryUseCase;
import io.trellis.assessment.application.selfstudy.usecase.reading.ListPracticeSetsQuery;
import io.trellis.assessment.application.selfstudy.usecase.reading.ListPracticeSetsUseCase;
import io.trellis.assessment.application.selfstudy.view.PracticeCheckView;
import io.trellis.assessment.application.selfstudy.view.PracticeProgressView;
import io.trellis.assessment.application.selfstudy.view.PracticeRunView;
import io.trellis.assessment.application.selfstudy.view.PracticeSetListItemView;
import io.trellis.assessment.application.selfstudy.view.PracticeSetView;
import io.trellis.assessment.application.selfstudy.view.PracticeSummaryView;
import io.trellis.assessment.web.rest.dto.selfstudy.PracticeCheckRequest;
import io.trellis.assessment.web.rest.dto.selfstudy.PracticeRunRequest;
import io.trellis.assessment.web.rest.dto.selfstudy.PracticeSetPage;
import io.trellis.assessment.web.rest.dto.selfstudy.PracticeSetRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A student's own practice sets and runs. The ETag of a set is the version of its content. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/practice-sets")
@RequiredArgsConstructor
class PracticeSetController {

  private final ListPracticeSetsUseCase listPracticeSets;
  private final GetPracticeSummaryUseCase getSummary;
  private final GetPracticeSetUseCase getPracticeSet;
  private final GetPracticeProgressUseCase getProgress;
  private final CreatePracticeSetUseCase createPracticeSet;
  private final UpdatePracticeSetUseCase updatePracticeSet;
  private final DeletePracticeSetUseCase deletePracticeSet;
  private final RecordPracticeRunUseCase recordRun;
  private final CheckPracticeAnswerUseCase checkAnswer;

  @GetMapping
  public PracticeSetPage listPracticeSets(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + ListPracticeSetsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String q) {
    final CursorPage<PracticeSetListItemView> page =
        listPracticeSets.execute(ctx, new ListPracticeSetsQuery(first, after, q));
    return new PracticeSetPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/summary")
  public PracticeSummaryView getPracticeSummary(final RequestContext ctx) {
    return getSummary.execute(ctx);
  }

  @GetMapping("/{id}")
  public ResponseEntity<PracticeSetView> getPracticeSet(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getPracticeSet.execute(ctx, id));
  }

  @GetMapping("/{id}/progress")
  public PracticeProgressView getPracticeProgress(
      final RequestContext ctx, @PathVariable final String id) {
    return getProgress.execute(ctx, id);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<PracticeSetView> createPracticeSet(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final PracticeSetRequest request) {
    final PracticeSetView created =
        createPracticeSet.execute(ctx, request.toContent(), idempotencyKey);
    return ResponseEntity.created(URI.create("/api/me/practice-sets/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<PracticeSetView> updatePracticeSet(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final PracticeSetRequest request) {
    return withETag(
        updatePracticeSet.execute(
            ctx, id, AssessmentETags.expectedVersion(ifMatch), request.toContent()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public void deletePracticeSet(final RequestContext ctx, @PathVariable final String id) {
    deletePracticeSet.execute(ctx, id);
  }

  @PostMapping("/{id}/questions/{questionId}/check")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public PracticeCheckView checkPracticeAnswer(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String questionId,
      @Valid @RequestBody final PracticeCheckRequest request) {
    return checkAnswer.execute(ctx, id, request.toReply(questionId));
  }

  @PostMapping("/{id}/runs")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public PracticeRunView recordPracticeRun(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final PracticeRunRequest request) {
    return recordRun.execute(ctx, id, request.toCommand());
  }

  private static ResponseEntity<PracticeSetView> withETag(final PracticeSetView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
