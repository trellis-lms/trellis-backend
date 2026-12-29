package io.trellis.identity.web.rest;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.PageSize;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.feedback.ChangeFeedbackStateUseCase;
import io.trellis.identity.application.usecase.feedback.ListFeedbackQuery;
import io.trellis.identity.application.usecase.feedback.ListFeedbackUseCase;
import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.identity.web.rest.dto.feedback.AdminFeedbackPage;
import io.trellis.identity.web.rest.dto.feedback.AdminFeedbackView;
import io.trellis.identity.web.rest.dto.feedback.ChangeFeedbackStateRequest;
import io.trellis.identity.web.rest.mapper.FeedbackResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Administrator surface over what people sent. */
@RestController
@RequestMapping("/api/admin/feedback")
@RequiredArgsConstructor
class AdminFeedbackController {
  private final ListFeedbackUseCase listFeedback;
  private final ChangeFeedbackStateUseCase changeFeedbackState;

  @GetMapping
  AdminFeedbackPage listFeedback(
      final RequestContext ctx,
      @RequestParam(defaultValue = PageSize.DEFAULT_TEXT) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String q,
      @Parameter(schema = @Schema(implementation = FeedbackKind.class))
          @RequestParam(required = false)
          final String kind,
      @Parameter(schema = @Schema(implementation = FeedbackState.class))
          @RequestParam(required = false)
          final String state) {
    final ListFeedbackQuery query = new ListFeedbackQuery(q, kind, state);
    return FeedbackResponseMapper.toAdminFeedbackPage(
        listFeedback.execute(ctx, query, after, first));
  }

  @PutMapping("/{id}/state")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public ResponseEntity<AdminFeedbackView> changeFeedbackState(
      final RequestContext ctx,
      @PathVariable final long id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final ChangeFeedbackStateRequest request) {
    final AdminFeedback changed =
        changeFeedbackState.execute(
            ctx,
            id,
            VersionETags.parse(ifMatch, IdentityErrorCode.FEEDBACK_INVALID_PRECONDITION),
            request.state());
    return ResponseEntity.ok()
        .eTag(VersionETags.of(changed.version()))
        .body(FeedbackResponseMapper.toAdminFeedbackView(changed));
  }
}
