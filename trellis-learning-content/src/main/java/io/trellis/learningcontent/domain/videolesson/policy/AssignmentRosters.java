package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Who an assignment is for. Nobody is copied in: an assigned student is an active member of one of
 * its classes who joined at or before the due date, or an active member who already has progress.
 * Someone in two of the classes counts once. Whoever did some work and left is a former member. A
 * cancelled assignment is read as it stood when it was cancelled.
 */
public final class AssignmentRosters {
  private AssignmentRosters() {}

  /** An active place in a class. */
  public record Member(Long classId, Long studentId, Instant joinedAt) {}

  /** The roster of a lesson that ends without an exam. */
  public static List<AssignedStudent> of(
      final VideoAssignment assignment,
      final List<Member> members,
      final List<AssignmentProgress> progress,
      final Instant now) {
    return of(assignment, members, progress, Map.of(), now);
  }

  /**
   * @param quizzes where each student stands with the exam, by student id; empty without one
   * @param members active members, at least those of the assignment's classes
   * @param progress the progress rows of this assignment
   * @return assigned students and then former members, each once, in no particular order otherwise
   */
  public static List<AssignedStudent> of(
      final VideoAssignment assignment,
      final List<Member> members,
      final List<AssignmentProgress> progress,
      final Map<Long, QuizStanding> quizzes,
      final Instant now) {
    final Map<Long, AssignmentProgress> rows =
        progress.stream().collect(Collectors.toMap(AssignmentProgress::studentId, row -> row));
    final Map<Long, List<Member>> byClass =
        members.stream().collect(Collectors.groupingBy(Member::classId));
    final Map<Long, AssignedStudent> students = new LinkedHashMap<>();
    final Map<Long, Long> present = new LinkedHashMap<>();

    final Instant asOf = assignment.isCancelled() ? assignment.cancelledAt() : now;
    final Instant joinedBy =
        assignment.isCancelled() && assignment.cancelledAt().isBefore(assignment.dueAt())
            ? assignment.cancelledAt()
            : assignment.dueAt();

    for (final Long classId : assignment.classIds()) {
      for (final Member member : byClass.getOrDefault(classId, List.of())) {
        present.putIfAbsent(member.studentId(), classId);
        final AssignmentProgress row = rows.get(member.studentId());
        if (row != null || !member.joinedAt().isAfter(joinedBy)) {
          students.putIfAbsent(
              member.studentId(),
              student(assignment, member.studentId(), classId, false, row, quizzes, asOf));
        }
      }
    }

    final List<AssignedStudent> roster = new ArrayList<>(students.values());
    rows.values().stream()
        .filter(row -> !present.containsKey(row.studentId()))
        .forEach(
            row ->
                roster.add(student(assignment, row.studentId(), null, true, row, quizzes, asOf)));
    return roster;
  }

  private static AssignedStudent student(
      final VideoAssignment assignment,
      final Long studentId,
      final Long classId,
      final boolean former,
      final AssignmentProgress row,
      final Map<Long, QuizStanding> quizzes,
      final Instant now) {
    final Instant completedAt = row == null ? null : row.completedAt();
    final QuizStanding quiz = quizzes.get(studentId);
    return new AssignedStudent(
        studentId,
        classId,
        former,
        row != null,
        RosterStatus.of(row != null, completedAt, quiz, assignment.dueAt(), now),
        QuizStanding.finishedAt(completedAt, quiz),
        quiz == null ? null : quiz.state());
  }
}
