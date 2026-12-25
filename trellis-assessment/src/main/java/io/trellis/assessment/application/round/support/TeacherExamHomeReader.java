package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.HomeRound;
import io.trellis.assessment.api.TeacherExamHome;
import io.trellis.assessment.api.TeacherExamSummary;
import io.trellis.assessment.application.gradebook.port.GradebookHomeFigures;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.port.GradebookScope;
import io.trellis.assessment.application.round.mapper.RoundMapper;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The teacher's rounds that need them now. The figures are the gradebook's own rows added up, so
 * the home and the gradebook cannot disagree. A fixed number of queries, however many rounds,
 * classes or students there are.
 */
@Service
@RequiredArgsConstructor
public class TeacherExamHomeReader implements TeacherExamHome {
  private static final int TO_MARK_FIRST = 0;
  private static final int LIVE_NEXT = 1;
  private static final int READY_LAST = 2;

  private final GradebookQueries gradebookQueries;
  private final RoundQueries roundQueries;
  private final RoundRepository roundRepository;
  private final RoundViews roundViews;
  private final ClassRoster classRoster;
  private final RoundClock clock;

  @Override
  public TeacherExamSummary summaryOf(final Long ownerId, final int limit) {
    final Instant now = clock.now();
    final GradebookHomeFigures figures = gradebookQueries.homeFigures(scopeOf(ownerId), now);
    final Set<Long> live = new HashSet<>(roundQueries.liveIdsOwnedBy(ownerId, now));

    final Set<Long> attention = new LinkedHashSet<>(live);
    figures
        .rounds()
        .forEach(
            (id, round) -> {
              if (round.toMark() > 0 || round.ready() > 0) {
                attention.add(id);
              }
            });
    final List<Long> first =
        attention.stream()
            .sorted(
                Comparator.comparingInt((Long id) -> urgency(figures, live, id))
                    .thenComparing(Comparator.reverseOrder()))
            .limit(limit)
            .toList();

    return new TeacherExamSummary(
        figures.rounds().values().stream().mapToLong(GradebookHomeFigures.Round::toMark).sum(),
        live.size(),
        attention.size(),
        roundsOf(first, figures, now),
        figures.toMarkByClass());
  }

  /** Papers to mark first, then rounds still running, then rounds ready to release. */
  private static int urgency(
      final GradebookHomeFigures figures, final Set<Long> live, final Long roundId) {
    if (figures.rounds().getOrDefault(roundId, GradebookHomeFigures.Round.NONE).toMark() > 0) {
      return TO_MARK_FIRST;
    }
    return live.contains(roundId) ? LIVE_NEXT : READY_LAST;
  }

  /** Counting needs nobody's name, so only the places in the teacher's classes go in. */
  private GradebookScope scopeOf(final Long ownerId) {
    final List<Long> classIds =
        classRoster.ownedBy(ownerId).stream().map(ClassHead::classId).toList();
    final Map<Long, Long> ranks = new HashMap<>();
    classIds.forEach(id -> ranks.put(id, (long) ranks.size()));
    final List<ClassMembership> members = classRoster.activeMembersOf(classIds);
    return new GradebookScope(
        ownerId,
        Map.of(),
        members.stream()
            .map(
                member ->
                    new GradebookScope.Membership(
                        member.classId(), member.studentId(), ranks.get(member.classId())))
            .toList(),
        null);
  }

  private List<HomeRound> roundsOf(
      final List<Long> ids, final GradebookHomeFigures figures, final Instant now) {
    final CursorPage<ExamRound> ordered =
        new CursorPage<>(roundRepository.findAllById(ids), null, false);
    return roundViews.listViewsOf(ordered, now).items().stream()
        .map(
            view ->
                RoundMapper.toHomeRound(
                    view,
                    figures
                        .rounds()
                        .getOrDefault(Long.valueOf(view.id()), GradebookHomeFigures.Round.NONE)))
        .toList();
  }
}
