package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.round.usecase.participants.ListRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.RestrictRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.SendRoundReminderUseCase;
import io.trellis.assessment.application.round.usecase.participants.SetRoundAliasUseCase;
import io.trellis.assessment.application.round.view.CreatedRoundReminderView;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.web.rest.dto.rounds.RoundAliasRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundReminderRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundRestrictionRequest;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import jakarta.validation.Valid;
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

/** REST for the students of a round and the reminders sent to them. */
@RestController
@RequestMapping("/api/exam-rounds/{id}")
@RequiredArgsConstructor
class ExamRoundParticipantController {

  private final ListRoundParticipantsUseCase listParticipants;
  private final RestrictRoundParticipantsUseCase restrictParticipants;
  private final SetRoundAliasUseCase setAlias;
  private final SendRoundReminderUseCase sendReminder;

  @GetMapping("/participants")
  public RoundParticipantsView listExamRoundParticipants(
      final RequestContext ctx, @PathVariable final String id) {
    return listParticipants.execute(ctx, id);
  }

  @PostMapping("/participants/restrict")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView restrictExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundRestrictionRequest request) {
    return restrictParticipants.execute(ctx, id, request.studentIds(), request.reason(), true);
  }

  @PostMapping("/participants/restore")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView restoreExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundRestrictionRequest request) {
    return restrictParticipants.execute(ctx, id, request.studentIds(), request.reason(), false);
  }

  @PutMapping("/participants/{studentId}/alias")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView setExamRoundAlias(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String studentId,
      @Valid @RequestBody final RoundAliasRequest request) {
    return setAlias.execute(ctx, id, studentId, request.alias(), request.reason());
  }

  @PostMapping("/reminders")
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_REMINDER)
  public CreatedRoundReminderView sendExamRoundReminder(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final RoundReminderRequest request) {
    return sendReminder.execute(ctx, id, request.studentIds(), request.text(), idempotencyKey);
  }
}
