package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.bank.usecase.authoring.ArchiveQuestionBankUseCase;
import io.trellis.assessment.application.bank.usecase.authoring.CreateQuestionBankUseCase;
import io.trellis.assessment.application.bank.usecase.authoring.RenameQuestionBankUseCase;
import io.trellis.assessment.application.bank.usecase.reading.ListQuestionBanksUseCase;
import io.trellis.assessment.application.bank.view.QuestionBankView;
import io.trellis.assessment.web.rest.dto.authoring.QuestionBankRequest;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * REST for the question banks of their owner. Every change requires the ETag in {@code If-Match}.
 */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/question-banks")
@RequiredArgsConstructor
class QuestionBankController {

  private final ListQuestionBanksUseCase listBanks;
  private final CreateQuestionBankUseCase createBank;
  private final RenameQuestionBankUseCase renameBank;
  private final ArchiveQuestionBankUseCase archiveBank;

  @GetMapping
  public List<QuestionBankView> listQuestionBanks(final RequestContext ctx) {
    return listBanks.execute(ctx);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionBankView> createQuestionBank(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final QuestionBankRequest request) {
    final QuestionBankView created = createBank.execute(ctx, request.toDetails(), idempotencyKey);
    return ResponseEntity.created(URI.create("/api/question-banks/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionBankView> renameQuestionBank(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final QuestionBankRequest request) {
    return withETag(
        renameBank.execute(ctx, id, AssessmentETags.expectedVersion(ifMatch), request.toDetails()));
  }

  @PostMapping("/{id}/archive")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ResponseEntity<QuestionBankView> archiveQuestionBank(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(archiveBank.execute(ctx, id, AssessmentETags.expectedVersion(ifMatch)));
  }

  private static ResponseEntity<QuestionBankView> withETag(final QuestionBankView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
