package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.round.mapper.RoundMapper;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.RoundClassView;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.application.round.view.RoundListItemView;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Puts rounds together with what they show from elsewhere, in a fixed number of queries. */
@Service
@RequiredArgsConstructor
public class RoundViews {
  private final RoundRepository roundRepository;
  private final RoundQueries roundQueries;
  private final RoundRoster roster;
  private final ClassRoster classRoster;
  private final RoundClock clock;

  public RoundView viewOf(final ExamRound round) {
    return RoundMapper.toView(
        round,
        roundQueries.examsOf(List.of(round.id())).get(round.id()),
        classesOf(round, classRoster.classes(round.settings().classIds())),
        roster.seatsOf(List.of(round)).get(round.id()).size(),
        roundRepository.participantCountsOf(round.id(), clock.now()),
        roundRepository.remindersOf(round.id()),
        clock.now());
  }

  public CursorPage<RoundListItemView> listViewsOf(
      final CursorPage<ExamRound> page, final Instant now) {
    final List<ExamRound> rounds = page.items();
    final Map<Long, RoundExamView> exams =
        roundQueries.examsOf(rounds.stream().map(ExamRound::id).toList());
    final Map<Long, ClassHead> heads =
        classRoster.classes(
            rounds.stream()
                .flatMap(round -> round.settings().classIds().stream())
                .distinct()
                .toList());
    final Map<Long, Set<Taker>> seats = roster.seatsOf(rounds);
    return page.map(
        round ->
            RoundMapper.toListItemView(
                round,
                exams.get(round.id()),
                classesOf(round, heads),
                seats.get(round.id()).size(),
                now));
  }

  private static List<RoundClassView> classesOf(
      final ExamRound round, final Map<Long, ClassHead> heads) {
    return round.settings().classIds().stream()
        .map(heads::get)
        .filter(Objects::nonNull)
        .map(RoundMapper::toClassView)
        .toList();
  }
}
