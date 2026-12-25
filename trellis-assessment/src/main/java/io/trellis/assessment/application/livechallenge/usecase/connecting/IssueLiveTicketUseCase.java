package io.trellis.assessment.application.livechallenge.usecase.connecting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.port.LiveTicketStore;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeLoader;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeProperties;
import io.trellis.assessment.application.livechallenge.support.LiveMembers;
import io.trellis.assessment.application.livechallenge.support.LiveTickets;
import io.trellis.assessment.application.livechallenge.view.LiveTicketView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A single-use ticket for one person and one room. The teacher of the room gets the host's; a
 * student of its class who was not removed, and finds a seat, gets a player's.
 */
@Service
@RequiredArgsConstructor
public class IssueLiveTicketUseCase {
  private final LiveChallengeLoader loader;
  private final LiveChallengeRepository repository;
  private final LiveMembers members;
  private final LiveTicketStore store;
  private final LiveTickets tickets;
  private final LiveChallengeProperties properties;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(
      anyOf = {
        AssessmentPermissions.LIVE_CHALLENGE_MANAGE,
        AssessmentPermissions.LIVE_CHALLENGE_PLAY
      })
  @Transactional
  @Observed(name = "live-challenge.ticket")
  public LiveTicketView execute(final RequestContext ctx, final String id) {
    final Long userId = Caller.ownerId(ctx);
    final LiveChallenge room = loader.require(id);
    final LiveRole role = room.ownerId().equals(userId) ? LiveRole.HOST : LiveRole.PLAYER;
    if (role == LiveRole.PLAYER) {
      requireSeat(room, userId, id);
    }
    if (room.phase().over()) {
      throw AssessmentErrors.liveOver(id);
    }

    final String ticket = tickets.next();
    final Instant expiresAt = clock.instant().plus(properties.ticketTtl());
    store.issue(tickets.hashOf(ticket), room.id(), userId, role, expiresAt);
    return new LiveTicketView(
        ticket, properties.publicUrl() + LiveProtocol.PATH + room.id(), expiresAt);
  }

  private void requireSeat(final LiveChallenge room, final Long userId, final String id) {
    final LiveParticipant me = repository.participantOf(room.id(), userId).orElse(null);
    if (!members.isMember(room.classId(), userId) || (me != null && me.removed())) {
      throw AssessmentErrors.liveChallengeNotFound(id);
    }
    if (me == null
        && !room.phase().over()
        && repository.participantsOf(room.id()).stream()
                .filter(participant -> !participant.removed())
                .count()
            >= LiveRules.MAX_PLAYERS) {
      throw AssessmentErrors.liveFull(id, LiveRules.MAX_PLAYERS);
    }
  }
}
