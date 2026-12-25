package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.learningcontent.api.HomeLesson;
import io.trellis.learningcontent.api.TeacherLessonHome;
import io.trellis.learningcontent.api.TeacherLessonSummary;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The teacher's running lessons, those with students overdue first, in a fixed number of queries
 * however many lessons and classes there are.
 */
@Service
@RequiredArgsConstructor
public class TeacherLessonHomeReader implements TeacherLessonHome {
  private final LessonOverviews overviews;
  private final VideoLessonRepository lessonRepository;
  private final ClassRoster classRoster;
  private final Clock clock;

  private record Running(
      long lessonId, List<VideoAssignment> assignments, Instant dueAt, AssignmentFigures figures) {}

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  public TeacherLessonSummary summaryOf(final Long ownerId, final int limit) {
    final Instant now = DatabaseInstants.now(clock);
    final LessonOverviews.Given given = overviews.givenBy(ownerId, now);
    final List<Running> running =
        given.assignments().stream()
            .collect(Collectors.groupingBy(VideoAssignment::lessonId))
            .entrySet()
            .stream()
            .filter(entry -> entry.getValue().stream().anyMatch(a -> a.isLive(now)))
            .map(entry -> runningOf(entry.getKey(), entry.getValue(), given.rosters(), now))
            .toList();
    final List<Running> first =
        running.stream()
            .sorted(
                Comparator.comparingInt((Running lesson) -> lesson.figures().overdue())
                    .reversed()
                    .thenComparing(Running::dueAt)
                    .thenComparing(Running::lessonId, Comparator.reverseOrder()))
            .limit(limit)
            .toList();

    return new TeacherLessonSummary(
        running.size(),
        running.stream().mapToLong(lesson -> lesson.figures().overdue()).sum(),
        linesOf(first));
  }

  private static Running runningOf(
      final long lessonId,
      final List<VideoAssignment> assignments,
      final Map<Long, List<AssignedStudent>> rosters,
      final Instant now) {
    return new Running(
        lessonId,
        assignments,
        assignments.stream()
            .filter(assignment -> assignment.isLive(now))
            .map(VideoAssignment::dueAt)
            .min(Comparator.naturalOrder())
            .orElseThrow(),
        assignments.stream()
            .map(assignment -> AssignmentFigures.of(rosters.get(assignment.id())))
            .reduce(AssignmentFigures.NONE, AssignmentFigures::plus));
  }

  private List<HomeLesson> linesOf(final List<Running> running) {
    final Map<Long, VideoLesson> lessons =
        lessonRepository.findByIds(running.stream().map(Running::lessonId).toList()).stream()
            .collect(Collectors.toMap(VideoLesson::id, Function.identity()));
    final Map<Long, ClassHead> heads =
        classRoster.classes(
            running.stream()
                .map(Running::assignments)
                .flatMap(Collection::stream)
                .flatMap(assignment -> assignment.classIds().stream())
                .distinct()
                .toList());

    return running.stream()
        .map(
            line ->
                VideoLessonMapper.toHomeLesson(
                    lessons.get(line.lessonId()),
                    line.assignments(),
                    heads,
                    line.dueAt(),
                    line.figures()))
        .toList();
  }
}
