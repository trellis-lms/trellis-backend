package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.question.usecase.authoring.CreateQuestionUseCase;
import io.trellis.assessment.application.question.usecase.authoring.UpdateQuestionUseCase;
import io.trellis.assessment.application.question.usecase.reading.GetQuestionUseCase;
import io.trellis.assessment.application.question.usecase.reading.ListQuestionRevisionsUseCase;
import io.trellis.assessment.application.question.usecase.reading.ListQuestionsQuery;
import io.trellis.assessment.application.question.usecase.reading.ListQuestionsUseCase;
import io.trellis.assessment.application.question.view.QuestionRevisionListItemView;
import io.trellis.assessment.application.question.view.QuestionView;
import io.trellis.assessment.web.rest.dto.authoring.QuestionRequest;
import io.trellis.assessment.web.rest.dto.reading.QuestionPage;
import io.trellis.assessment.web.rest.mapper.QuestionResponseMapper;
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
 * REST for the questions of their owner. The ETag of a question is its current revision number; an
 * edit requires it back in {@code If-Match} and makes the next revision.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
class QuestionController {

  private final ListQuestionsUseCase listQuestions;
  private final GetQuestionUseCase getQuestion;
  private final ListQuestionRevisionsUseCase listRevisions;
  private final CreateQuestionUseCase createQuestion;
  private final UpdateQuestionUseCase updateQuestion;

  @GetMapping
  public QuestionPage listQuestions(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + ListQuestionsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String bankId,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final QuestionType type,
      @RequestParam(required = false) final QuestionDifficulty difficulty,
      @RequestParam(required = false) final String subject,
      @RequestParam(required = false) final String topic) {
    return QuestionResponseMapper.toQuestionPage(
        listQuestions.execute(
            ctx,
            new ListQuestionsQuery(first, after, bankId, q, type, difficulty, subject, topic)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<QuestionView> getQuestion(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getQuestion.execute(ctx, id));
  }

  @GetMapping("/{id}/revisions")
  public List<QuestionRevisionListItemView> listQuestionRevisions(
      final RequestContext ctx, @PathVariable final String id) {
    return listRevisions.execute(ctx, id);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionView> createQuestion(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final QuestionRequest request) {
    final String id =
        createQuestion.execute(ctx, request.bankId(), request.toBody(), idempotencyKey).id();
    final QuestionView created = getQuestion.execute(ctx, id);
    return ResponseEntity.created(URI.create("/api/questions/" + created.id()))
        .eTag(VersionETags.of(created.revision()))
        .body(created);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionView> updateQuestion(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final QuestionRequest request) {
    return withETag(
        updateQuestion.execute(
            ctx, id, AssessmentETags.expectedVersion(ifMatch), request.bankId(), request.toBody()));
  }

  private static ResponseEntity<QuestionView> withETag(final QuestionView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.revision())).body(view);
  }
}
