package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.video.policy.PracticeOutcomes;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** What the teacher reads about the students of one assignment, with a fixed number of queries. */
@Service
@RequiredArgsConstructor
public class RosterSheets {
  private final VideoAssignmentWorkRepository workRepository;
  private final ClassRoster classRoster;
  private final UserDisplayNames displayNames;

  /** Those to chase first, then by name; former members after everyone. */
  public List<RosterStudentView> rows(
      final VideoAssignment assignment,
      final List<Integer> keyCueIndexes,
      final List<AssignedStudent> students) {
    final List<Long> ids = students.stream().map(AssignedStudent::studentId).toList();
    final Map<Long, String> names = displayNames.namesOf(ids);
    final Map<Long, ClassHead> heads = classRoster.classes(assignment.classIds());
    final Map<Long, Set<LessonStep>> done =
        workRepository.doneStepsOf(assignment.id(), ids, keyCueIndexes);
    final Comparator<AssignedStudent> order =
        Comparator.comparing(AssignedStudent::formerMember)
            .thenComparing(AssignedStudent::status)
            .thenComparing(student -> SearchText.of(names.getOrDefault(student.studentId(), "")))
            .thenComparing(AssignedStudent::studentId);
    return students.stream()
        .sorted(order)
        .map(
            student ->
                VideoAssignmentMapper.toRosterStudentView(
                    student,
                    names.get(student.studentId()),
                    student.classId() == null ? null : heads.get(student.classId()).name(),
                    (int)
                        assignment.steps().stream()
                            .filter(done.getOrDefault(student.studentId(), Set.of())::contains)
                            .count()))
        .toList();
  }

  /** Every key sentence in video order; former members are not counted. */
  public List<SentenceFigures> figuresOf(
      final VideoAssignment assignment,
      final List<Integer> keyCueIndexes,
      final List<AssignedStudent> students) {
    final Map<Integer, SentenceFigures> figures =
        workRepository
            .figuresOf(
                assignment.id(),
                students.stream()
                    .filter(student -> !student.formerMember())
                    .map(AssignedStudent::studentId)
                    .toList(),
                keyCueIndexes,
                PracticeOutcomes.DICTATION_SHAKY_FROM)
            .stream()
            .collect(Collectors.toMap(SentenceFigures::cueIndex, Function.identity()));
    return keyCueIndexes.stream()
        .sorted()
        .map(index -> figures.getOrDefault(index, SentenceFigures.none(index)))
        .toList();
  }
}
