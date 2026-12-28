package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.questionset.usecase.sharing.ListQuestionSetSharesUseCase;
import io.trellis.assessment.application.questionset.usecase.sharing.RevokeQuestionSetShareUseCase;
import io.trellis.assessment.application.questionset.usecase.sharing.ShareQuestionSetUseCase;
import io.trellis.assessment.application.questionset.view.QuestionSetShareView;
import io.trellis.assessment.web.rest.dto.authoring.QuestionSetShareRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Who an exam is shared with; only its owner reaches these. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/question-sets/{id}/shares")
@RequiredArgsConstructor
class QuestionSetShareController {

  private final ListQuestionSetSharesUseCase listShares;
  private final ShareQuestionSetUseCase shareQuestionSet;
  private final RevokeQuestionSetShareUseCase revokeShare;

  @GetMapping
  public List<QuestionSetShareView> listQuestionSetShares(
      final RequestContext ctx, @PathVariable final String id) {
    return listShares.execute(ctx, id);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.SHARE)
  public QuestionSetShareView shareQuestionSet(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final QuestionSetShareRequest request) {
    return shareQuestionSet.execute(ctx, id, request.email()).share();
  }

  @DeleteMapping("/{shareId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public void revokeQuestionSetShare(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final String shareId) {
    revokeShare.execute(ctx, id, shareId);
  }
}
