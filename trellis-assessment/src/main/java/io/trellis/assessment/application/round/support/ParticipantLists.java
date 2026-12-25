package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.round.port.ParticipantFilter;
import io.trellis.assessment.application.round.port.ParticipantQueries;
import io.trellis.assessment.application.round.port.ParticipantScope;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.usecase.participants.ParticipantQuery;
import io.trellis.assessment.application.round.view.RoundParticipantCountsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.gradebook.policy.SearchFold;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.assessment.domain.round.policy.SeatOrder;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Picks seats of a round without building them: the pages of its list, its counts, and who a
 * command for everyone would reach. A fixed number of queries, however large the round.
 */
@Service
@RequiredArgsConstructor
public class ParticipantLists {
  private static final Set<PaperStatus> RELEASABLE = Set.of(PaperStatus.READY, PaperStatus.CHANGED);
  private static final Set<RoundParticipantStatus> STILL_TO_DO =
      Set.of(RoundParticipantStatus.NOT_STARTED, RoundParticipantStatus.IN_PROGRESS);

  private final ParticipantQueries queries;
  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final ClassRoster classRoster;
  private final TakerNames takerNames;
  private final RoundClock clock;

  /** The seats of one page in order, with the names they were ordered by. */
  public record SeatPage(CursorPage<Taker> seats, Map<Taker, TakerNames.SeatName> names) {}

  public SeatPage page(
      final ExamRound round, final ParticipantQuery query, final int limit, final String after) {
    final Set<Taker> seats = seatsOf(round);
    final Map<Taker, TakerNames.SeatName> names = takerNames.of(seats);
    final Map<Taker, String> sortNames =
        seats.stream()
            .collect(
                Collectors.toMap(
                    Function.identity(),
                    taker ->
                        SeatOrder.sortName(
                            names.getOrDefault(taker, TakerNames.SeatName.UNKNOWN).name())));
    final ParticipantFilter filter =
        new ParticipantFilter(
            narrowed(round, query, names),
            query.entry(),
            query.status() == null ? Set.of() : Set.of(query.status()),
            query.paperStatuses(),
            false);
    return new SeatPage(queries.page(scopeOf(round, sortNames), filter, after, limit), names);
  }

  public RoundParticipantCountsView counts(final ExamRound round) {
    final Set<Taker> seats = seatsOf(round);
    final int releasable =
        queries.count(
            unordered(round, seats),
            new ParticipantFilter(null, null, Set.of(), RELEASABLE, false));
    // Outside an open round a reminder reaches nobody.
    final int remindable =
        round.stateAt(clock.now()) == RoundState.OPEN ? remindable(round).size() : 0;
    return new RoundParticipantCountsView(seats.size(), remindable, releasable);
  }

  /**
   * The students who can still do the round: its audience, without the restricted, the voided and
   * those who handed in and have nothing running.
   */
  public Set<Taker> remindable(final ExamRound round) {
    final Set<Taker> audience =
        roster.activeStudentsOf(round).stream().map(Taker::student).collect(Collectors.toSet());
    return queries.matching(
        unordered(round, audience), new ParticipantFilter(null, null, STILL_TO_DO, Set.of(), true));
  }

  /** Those of the seats that are restricted, or handed in with nothing running. */
  public Set<Taker> done(final ExamRound round, final Collection<Taker> takers) {
    return queries.matching(
        unordered(round, takers),
        new ParticipantFilter(
            null,
            null,
            Set.of(RoundParticipantStatus.HANDED_IN, RoundParticipantStatus.RESTRICTED),
            Set.of(),
            false));
  }

  private Set<Taker> seatsOf(final ExamRound round) {
    return roster.seatsOf(List.of(round)).get(round.id());
  }

  private ParticipantScope unordered(final ExamRound round, final Collection<Taker> takers) {
    return scopeOf(
        round, takers.stream().collect(Collectors.toMap(Function.identity(), taker -> "")));
  }

  private ParticipantScope scopeOf(final ExamRound round, final Map<Taker, String> sortNames) {
    final Instant now = clock.now();
    return new ParticipantScope(
        round.id(), sortNames, RoundParticipants.idleStatus(round.stateAt(now)), now);
  }

  /** The seats the class and the search text leave, or null when neither is given. */
  private Set<Taker> narrowed(
      final ExamRound round,
      final ParticipantQuery query,
      final Map<Taker, TakerNames.SeatName> names) {
    final Set<Taker> found = query.q() == null ? null : matching(round, query.q(), names);
    if (query.classId() == null) {
      return found;
    }
    final Set<Taker> inClass = membersOf(round, query.classId());
    if (found != null) {
      inClass.retainAll(found);
    }
    return inClass;
  }

  /** A class the round was not given to has nobody in it. */
  private Set<Taker> membersOf(final ExamRound round, final String classId) {
    final List<Long> wanted =
        Caller.parseId(classId)
            .filter(round.settings().classIds()::contains)
            .map(List::of)
            .orElse(List.of());
    return classRoster.activeMembersOf(wanted).stream()
        .map(ClassMembership::studentId)
        .map(Taker::student)
        .collect(Collectors.toCollection(HashSet::new));
  }

  private Set<Taker> matching(
      final ExamRound round, final String text, final Map<Taker, TakerNames.SeatName> names) {
    final String wanted = SearchFold.fold(text);
    final Map<Taker, String> aliases = new HashMap<>();
    roundRepository
        .aliasedParticipantsOf(round.id())
        .forEach((RoundParticipant row) -> aliases.put(row.taker(), row.alias()));
    return names.entrySet().stream()
        .filter(
            entry ->
                contains(entry.getValue().name(), wanted)
                    || contains(entry.getValue().guestEmail(), wanted)
                    || contains(aliases.get(entry.getKey()), wanted))
        .map(Map.Entry::getKey)
        .collect(Collectors.toSet());
  }

  private static boolean contains(final String text, final String wanted) {
    return text != null && SearchFold.fold(text).contains(wanted);
  }
}
