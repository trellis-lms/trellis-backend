package io.trellis.assessment.application.livechallenge.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeLoader;
import io.trellis.assessment.application.livechallenge.support.LiveMembers;
import io.trellis.assessment.application.livechallenge.support.LiveResults;
import io.trellis.assessment.application.livechallenge.support.LiveViews;
import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeView;
import io.trellis.assessment.application.livechallenge.view.MyLiveResultView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.policy.LiveRanking;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A student's read: the head of a room of their class while it runs, the result of a finished room
 * they played, and the head alone of a cancelled room they had a seat in, unless they were removed.
 * Anything else answers "not found".
 */
@Service
@RequiredArgsConstructor
public class GetMyLiveChallengeUseCase {
  private final LiveChallengeLoader loader;
  private final LiveChallengeRepository repository;
  private final LiveMembers members;
  private final LiveResults results;
  private final LiveViews views;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.LIVE_CHALLENGE_PLAY)
  @Transactional(readOnly = true)
  @Observed(name = "live-challenge.my-get")
  public MyLiveChallengeView execute(final RequestContext ctx, final String id) {
    final Long studentId = Caller.ownerId(ctx);
    final LiveChallenge room = loader.require(id);
    final LiveParticipant me = repository.participantOf(room.id(), studentId).orElse(null);
    if (!visibleTo(room, me, studentId)) {
      throw AssessmentErrors.liveChallengeNotFound(id);
    }
    if (room.phase() != LiveChallengePhase.FINISHED) {
      return new MyLiveChallengeView(views.headOf(room), null);
    }

    final List<LiveRanking.Place> places = LiveRanking.rank(repository.participantsOf(room.id()));
    // A removed player reads what they did, and has no place among the others.
    final Integer rank =
        places.stream()
            .filter(place -> place.participant().studentId().equals(studentId))
            .map(LiveRanking.Place::rank)
            .findFirst()
            .orElse(null);
    return new MyLiveChallengeView(
        views.headOf(room),
        new MyLiveResultView(
            me.points(),
            rank,
            places.size(),
            me.correctCount(),
            results.questionsOf(room, results.answersOfSeated(room, places)),
            repository.answersOfStudent(room.id(), studentId).stream()
                .map(LiveResults::toAnswer)
                .toList()));
  }

  private boolean visibleTo(
      final LiveChallenge room, final LiveParticipant me, final Long studentId) {
    return switch (room.phase()) {
      case FINISHED -> me != null;
      case CANCELLED -> me != null && !me.removed();
      default -> (me == null || !me.removed()) && members.isMember(room.classId(), studentId);
    };
  }
}
