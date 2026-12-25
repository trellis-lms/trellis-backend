package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.assessment.api.RoundHead;
import io.trellis.assessment.api.RoundStanding;
import io.trellis.assessment.api.RoundStandings;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The exams that end lessons, read from assessment in one call for many assignments. */
@Service
@RequiredArgsConstructor
public class LessonQuizzes {
  private final RoundStandings roundStandings;

  /** By assignment id then student id; an assignment without an exam is absent. */
  public Map<Long, Map<Long, QuizStanding>> standingsOf(
      final Collection<VideoAssignment> assignments, final Collection<Long> studentIds) {
    final List<Long> roundIds = roundIdsOf(assignments);
    if (roundIds.isEmpty() || studentIds.isEmpty()) {
      return Map.of();
    }
    final Map<Long, Map<Long, RoundStanding>> rounds = roundStandings.of(roundIds, studentIds);
    return assignments.stream()
        .filter(assignment -> assignment.quizRoundId() != null)
        .collect(
            Collectors.toMap(
                VideoAssignment::id,
                assignment ->
                    rounds.get(assignment.quizRoundId()).entrySet().stream()
                        .collect(
                            Collectors.toMap(
                                Map.Entry::getKey, entry -> toStanding(entry.getValue())))));
  }

  /** Where one student stands with these exams, by round id. */
  public Map<Long, QuizState> statesOf(final List<Long> roundIds, final Long studentId) {
    if (roundIds.isEmpty()) {
      return Map.of();
    }
    final Map<Long, Map<Long, RoundStanding>> rounds =
        roundStandings.of(roundIds, List.of(studentId));
    return roundIds.stream()
        .collect(
            Collectors.toMap(
                Function.identity(),
                roundId -> toStanding(rounds.get(roundId).get(studentId)).state()));
  }

  /** The names of the exams of these assignments, by round id. */
  public Map<Long, RoundHead> headsOf(final Collection<VideoAssignment> assignments) {
    final List<Long> roundIds = roundIdsOf(assignments);
    return roundIds.isEmpty() ? Map.of() : roundStandings.heads(roundIds);
  }

  private static List<Long> roundIdsOf(final Collection<VideoAssignment> assignments) {
    return assignments.stream()
        .map(VideoAssignment::quizRoundId)
        .filter(Objects::nonNull)
        .distinct()
        .toList();
  }

  private static QuizStanding toStanding(final RoundStanding standing) {
    return new QuizStanding(
        switch (standing.state()) {
          case NONE -> QuizState.NONE;
          case HANDED_IN -> QuizState.HANDED_IN;
          case MISSED -> QuizState.MISSED;
          case WAITING -> QuizState.WAITING;
        },
        standing.firstHandedInAt());
  }
}
