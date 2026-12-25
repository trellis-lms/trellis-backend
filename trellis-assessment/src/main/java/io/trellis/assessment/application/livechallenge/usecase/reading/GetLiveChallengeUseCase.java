package io.trellis.assessment.application.livechallenge.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeLoader;
import io.trellis.assessment.application.livechallenge.support.LiveResults;
import io.trellis.assessment.application.livechallenge.support.LiveViews;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeView;
import io.trellis.assessment.application.livechallenge.view.LiveResultsView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import io.trellis.assessment.domain.livechallenge.policy.LiveRanking;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The teacher's read of their room, with results by player and by question once it ended. */
@Service
@RequiredArgsConstructor
public class GetLiveChallengeUseCase {
  private final LiveChallengeLoader loader;
  private final LiveChallengeRepository repository;
  private final LiveResults results;
  private final LiveViews views;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.LIVE_CHALLENGE_READ)
  @Transactional(readOnly = true)
  @Observed(name = "live-challenge.get")
  public LiveChallengeView execute(final RequestContext ctx, final String id) {
    final LiveChallenge room = loader.requireOwned(ctx, id);
    if (room.phase() != LiveChallengePhase.FINISHED) {
      return new LiveChallengeView(views.headOf(room), null);
    }
    final List<LiveRanking.Place> places = LiveRanking.rank(repository.participantsOf(room.id()));
    final List<LiveSubmission> answers = results.answersOfSeated(room, places);
    return new LiveChallengeView(
        views.headOf(room),
        new LiveResultsView(
            results.playersOf(room, places, answers), results.questionsOf(room, answers)));
  }
}
