package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveMembers;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gives seats to students arriving at a room, up to its limit. */
@Service
@RequiredArgsConstructor
public class SeatLivePlayersUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;
  private final LiveMembers members;
  private final UserDisplayNames names;

  @Transactional
  public SeatedLivePlayers execute(
      final RequestContext ctx,
      final Long id,
      final long epoch,
      final Long classId,
      final List<Long> studentIds) {
    final Set<Long> classMembers = members.membersOf(classId);
    final Set<Long> notInClass =
        studentIds.stream()
            .filter(studentId -> !classMembers.contains(studentId))
            .collect(Collectors.toSet());
    notInClass.forEach(studentId -> repository.remove(id, epoch, studentId, clock.instant()));
    final List<Long> asking = studentIds.stream().filter(classMembers::contains).toList();
    if (!repository.seat(id, epoch, asking, LiveRules.MAX_PLAYERS, clock.instant())) {
      throw AssessmentErrors.liveRoomLost(id);
    }

    final Map<Long, LiveParticipant> rows =
        repository.participantsOf(id).stream()
            .collect(Collectors.toMap(LiveParticipant::studentId, Function.identity()));
    final Set<Long> removed = new LinkedHashSet<>();
    final Set<Long> noSeat = new LinkedHashSet<>();
    final Map<Long, LiveParticipant> seated = new LinkedHashMap<>();
    for (final Long studentId : asking) {
      final LiveParticipant row = rows.get(studentId);
      if (row == null) {
        noSeat.add(studentId);
      } else if (row.removed()) {
        removed.add(studentId);
      } else {
        seated.put(studentId, row);
      }
    }
    return new SeatedLivePlayers(
        seated, names.namesOf(seated.keySet()), notInClass, removed, noSeat);
  }
}
