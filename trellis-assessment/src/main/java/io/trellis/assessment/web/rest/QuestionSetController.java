package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.questionset.usecase.authoring.CopyQuestionsUseCase;
import io.trellis.assessment.application.questionset.usecase.authoring.CreateQuestionSetUseCase;
import io.trellis.assessment.application.questionset.usecase.authoring.SaveQuestionSetUseCase;
import io.trellis.assessment.application.questionset.usecase.reading.GetQuestionSetUseCase;
import io.trellis.assessment.application.questionset.usecase.reading.ListQuestionSetRevisionsUseCase;
import io.trellis.assessment.application.questionset.usecase.reading.ListQuestionSetsQuery;
import io.trellis.assessment.application.questionset.usecase.reading.ListQuestionSetsUseCase;
import io.trellis.assessment.application.questionset.view.QuestionSetRevisionListItemView;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.web.rest.dto.authoring.QuestionCopyRequest;
import io.trellis.assessment.web.rest.dto.authoring.QuestionSetRequest;
import io.trellis.assessment.web.rest.dto.reading.QuestionSetPage;
import io.trellis.assessment.web.rest.mapper.QuestionSetResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
 * REST for the exams of their owner. The ETag of an exam is its latest revision number; saving
 * requires it back in {@code If-Match} and appends the next revision.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/question-sets")
@RequiredArgsConstructor
class QuestionSetController {

  private final ListQuestionSetsUseCase listQuestionSets;
  private final GetQuestionSetUseCase getQuestionSet;
  private final ListQuestionSetRevisionsUseCase listRevisions;
  private final CreateQuestionSetUseCase createQuestionSet;
  private final SaveQuestionSetUseCase saveQuestionSet;
  private final CopyQuestionsUseCase copyQuestions;

  @GetMapping
  public QuestionSetPage listQuestionSets(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + ListQuestionSetsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return QuestionSetResponseMapper.toQuestionSetPage(
        listQuestionSets.execute(ctx, new ListQuestionSetsQuery(first, after)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<QuestionSetView> getQuestionSet(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getQuestionSet.execute(ctx, id, null));
  }

  @GetMapping("/{id}/revisions")
  public List<QuestionSetRevisionListItemView> listQuestionSetRevisions(
      final RequestContext ctx, @PathVariable final String id) {
    return listRevisions.execute(ctx, id);
  }

  @GetMapping("/{id}/revisions/{number}")
  public QuestionSetView getQuestionSetRevision(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final int number) {
    return getQuestionSet.execute(ctx, id, number);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionSetView> createQuestionSet(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final QuestionSetRequest request) {
    final String id =
        createQuestionSet.execute(ctx, request.bankId(), request.toContent(), idempotencyKey).id();
    final QuestionSetView created = getQuestionSet.execute(ctx, id, null);
    return ResponseEntity.created(URI.create("/api/question-sets/" + created.id()))
        .eTag(VersionETags.of(created.revision()))
        .body(created);
  }

  @PutMapping("/{id}/content")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionSetView> saveQuestionSet(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final QuestionSetRequest request) {
    return withETag(
        saveQuestionSet.execute(
            ctx,
            id,
            AssessmentETags.expectedVersion(ifMatch),
            request.bankId(),
            request.toContent()));
  }

  @PostMapping("/{id}/question-copies")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionSetView> copyQuestions(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final QuestionCopyRequest request) {
    return withETag(
        copyQuestions.execute(
            ctx,
            id,
            AssessmentETags.expectedVersion(ifMatch),
            request.sourceQuestionSetId(),
            request.questionRevisionIds()));
  }

  private static ResponseEntity<QuestionSetView> withETag(final QuestionSetView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.revision())).body(view);
  }
}
