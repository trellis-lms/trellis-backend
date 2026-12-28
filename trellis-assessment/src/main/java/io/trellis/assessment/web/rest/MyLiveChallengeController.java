package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.LiveChallengeState;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.livechallenge.usecase.reading.GetMyLiveChallengeUseCase;
import io.trellis.assessment.application.livechallenge.usecase.reading.ListLiveChallengesQuery;
import io.trellis.assessment.application.livechallenge.usecase.reading.ListMyLiveChallengesUseCase;
import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeView;
import io.trellis.assessment.web.rest.dto.live.MyLiveChallengePage;
import io.trellis.assessment.web.rest.mapper.LiveChallengeResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A student's live challenges: those open for their classes and those they played. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/live-challenges")
@RequiredArgsConstructor
class MyLiveChallengeController {

  private final ListMyLiveChallengesUseCase listChallenges;
  private final GetMyLiveChallengeUseCase getChallenge;

  @GetMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.LIVE_READ)
  public MyLiveChallengePage listMyLiveChallenges(
      final RequestContext ctx,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final LiveChallengeState state,
      @RequestParam(defaultValue = "" + ListLiveChallengesQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return LiveChallengeResponseMapper.toMyLiveChallengePage(
        listChallenges.execute(ctx, new ListLiveChallengesQuery(classId, state, first, after)));
  }

  @GetMapping("/{id}")
  @RateLimited(policy = AssessmentRateLimitPolicies.LIVE_READ)
  public MyLiveChallengeView getMyLiveChallenge(
      final RequestContext ctx, @PathVariable final String id) {
    return getChallenge.execute(ctx, id);
  }
}
