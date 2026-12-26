package io.trellis.learningcontent.domain.videolesson.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.val;
import org.junit.jupiter.api.Test;

class AssignmentRostersTest {
  private static final Instant DUE = Instant.parse("2026-03-10T00:00:00Z");
  private static final Instant BEFORE = DUE.minusSeconds(1);
  private static final Instant AFTER = DUE.plusSeconds(1);

  @Test
  void aStudentIsAssignedByJoiningBeforeTheDueDateOrByHavingWorked() {
    // Given
    val members =
        List.of(
            new AssignmentRosters.Member(1L, 10L, BEFORE),
            new AssignmentRosters.Member(2L, 10L, BEFORE),
            new AssignmentRosters.Member(2L, 11L, DUE),
            new AssignmentRosters.Member(2L, 12L, AFTER),
            new AssignmentRosters.Member(2L, 13L, AFTER),
            new AssignmentRosters.Member(9L, 14L, BEFORE));
    val progress =
        List.of(new AssignmentProgress(5L, 13L, null), new AssignmentProgress(5L, 15L, AFTER));

    // When
    val roster = AssignmentRosters.of(assignment(), members, progress, BEFORE);

    // Then
    val byStudent =
        roster.stream().collect(Collectors.toMap(AssignedStudent::studentId, row -> row));
    assertEquals(
        Map.of(10L, false, 11L, false, 13L, false, 15L, true),
        roster.stream()
            .collect(Collectors.toMap(AssignedStudent::studentId, AssignedStudent::formerMember)));
    assertEquals(1L, byStudent.get(10L).classId());
    assertNull(byStudent.get(15L).classId());
    assertEquals(new AssignmentFigures(3, 1, 0, 0), AssignmentFigures.of(roster));
  }

  @Test
  void theStatusFollowsTheDueDateToTheMoment() {
    // When & Then
    assertEquals(RosterStatus.NOT_STARTED, RosterStatus.of(false, null, DUE, DUE));
    assertEquals(RosterStatus.STARTED, RosterStatus.of(true, null, DUE, DUE));
    assertEquals(RosterStatus.OVERDUE, RosterStatus.of(true, null, DUE, AFTER));
    assertEquals(RosterStatus.COMPLETED, RosterStatus.of(true, DUE, DUE, AFTER));
    assertEquals(RosterStatus.COMPLETED_LATE, RosterStatus.of(true, AFTER, DUE, AFTER));
  }

  @Test
  void anExamHoldsBackTheFinishAndDatesItByTheLaterOfStepsAndFirstHandIn() {
    // Given
    val handedLate = new QuizStanding(QuizState.HANDED_IN, AFTER);
    val handedEarly = new QuizStanding(QuizState.HANDED_IN, BEFORE);
    val waiting = new QuizStanding(QuizState.WAITING, null);
    val missed = new QuizStanding(QuizState.MISSED, null);
    val cancelled = new QuizStanding(QuizState.NONE, null);

    // When & Then
    assertEquals(AFTER, QuizStanding.finishedAt(BEFORE, handedLate));
    assertEquals(DUE, QuizStanding.finishedAt(DUE, handedEarly));
    assertNull(QuizStanding.finishedAt(BEFORE, waiting));
    assertNull(QuizStanding.finishedAt(null, handedEarly));
    assertEquals(BEFORE, QuizStanding.finishedAt(BEFORE, cancelled));
    assertEquals(
        RosterStatus.COMPLETED_LATE, RosterStatus.of(true, BEFORE, handedLate, DUE, AFTER));
    assertEquals(RosterStatus.STARTED, RosterStatus.of(true, BEFORE, waiting, DUE, DUE));
    assertEquals(RosterStatus.OVERDUE, RosterStatus.of(true, BEFORE, waiting, DUE, AFTER));
    assertEquals(RosterStatus.QUIZ_MISSED, RosterStatus.of(true, BEFORE, missed, DUE, BEFORE));
    assertEquals(RosterStatus.OVERDUE, RosterStatus.of(true, null, missed, DUE, AFTER));
  }

  @Test
  void theCompletionRateIsAWholePercentOfTheAssigned() {
    // When & Then
    assertNull(AssignmentFigures.NONE.completionRate());
    assertEquals(67, new AssignmentFigures(3, 0, 2, 0).completionRate());
  }

  private static VideoAssignment assignment() {
    return new VideoAssignment(
        5L,
        1L,
        2L,
        1,
        List.of(1L, 2L),
        BEFORE,
        DUE,
        List.of(LessonStep.WATCH),
        null,
        null,
        BEFORE,
        null,
        0);
  }
}
