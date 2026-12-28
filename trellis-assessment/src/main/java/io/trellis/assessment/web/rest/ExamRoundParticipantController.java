package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.grading.usecase.ReleaseResultsUseCase;
import io.trellis.assessment.application.round.usecase.participants.CountRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.InvalidateRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.ListRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.ParticipantQuery;
import io.trellis.assessment.application.round.usecase.participants.RemoveGuestDetailsUseCase;
import io.trellis.assessment.application.round.usecase.participants.RestrictRoundParticipantsUseCase;
import io.trellis.assessment.application.round.usecase.participants.SendRoundReminderUseCase;
import io.trellis.assessment.application.round.usecase.participants.SetRoundAliasUseCase;
import io.trellis.assessment.application.round.view.CreatedRoundReminderView;
import io.trellis.assessment.application.round.view.RoundParticipantCountsView;
import io.trellis.assessment.application.round.view.RoundParticipantView;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.web.rest.dto.grading.ReleaseRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundAliasRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundParticipantPage;
import io.trellis.assessment.web.rest.dto.rounds.RoundReminderRequest;
import io.trellis.assessment.web.rest.dto.rounds.RoundRestrictionRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.page.CursorPage;
import jakarta.validation.Valid;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

/** REST for the students and guests of a round, and the reminders sent to students. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/exam-rounds/{id}")
@RequiredArgsConstructor
class ExamRoundParticipantController {

  private final ListRoundParticipantsUseCase listParticipants;
  private final CountRoundParticipantsUseCase countParticipants;
  private final RestrictRoundParticipantsUseCase restrictParticipants;
  private final SetRoundAliasUseCase setAlias;
  private final SendRoundReminderUseCase sendReminder;
  private final InvalidateRoundParticipantsUseCase invalidateParticipants;
  private final ReleaseResultsUseCase releaseResults;
  private final RemoveGuestDetailsUseCase removeGuestDetails;

  @GetMapping("/participants")
  public RoundParticipantPage listExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final RoundSeatEntry entry,
      @RequestParam(required = false) final RoundParticipantStatus status,
      @RequestParam(required = false) final Set<PaperStatus> paperStatus,
      @RequestParam(defaultValue = "" + ListRoundParticipantsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<RoundParticipantView> page =
        listParticipants.execute(
            ctx, id, new ParticipantQuery(q, classId, entry, status, paperStatus), first, after);
    return new RoundParticipantPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/participants/counts")
  public RoundParticipantCountsView countExamRoundParticipants(
      final RequestContext ctx, @PathVariable final String id) {
    return countParticipants.execute(ctx, id);
  }

  @PostMapping("/participants/restrict")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView restrictExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundRestrictionRequest request) {
    return restrictParticipants.execute(ctx, id, request.seats(), request.reason(), true);
  }

  @PostMapping("/participants/restore")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView restoreExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundRestrictionRequest request) {
    return restrictParticipants.execute(ctx, id, request.seats(), request.reason(), false);
  }

  @PutMapping("/participants/{studentId}/alias")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView setExamRoundAlias(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String studentId,
      @Valid @RequestBody final RoundAliasRequest request) {
    return setAlias.execute(
        ctx, id, ChosenSeats.student(studentId), request.alias(), request.reason());
  }

  @PutMapping("/guests/{guestId}/alias")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView setExamRoundGuestAlias(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String guestId,
      @Valid @RequestBody final RoundAliasRequest request) {
    return setAlias.execute(ctx, id, ChosenSeats.guest(guestId), request.alias(), request.reason());
  }

  @DeleteMapping("/guests/{guestId}/details")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView removeExamRoundGuestDetails(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final String guestId) {
    return removeGuestDetails.execute(ctx, id, guestId);
  }

  @PostMapping("/participants/invalidate")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView invalidateExamRoundParticipants(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RoundRestrictionRequest request) {
    return invalidateParticipants.execute(ctx, id, request.seats(), request.reason());
  }

  @PostMapping("/releases")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public RoundParticipantsView releaseExamRoundResults(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final ReleaseRequest request) {
    return releaseResults.execute(ctx, id, request.choices());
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
    return sendReminder.execute(
        ctx, id, request.studentIds(), request.guestIds(), request.text(), idempotencyKey);
  }
}
