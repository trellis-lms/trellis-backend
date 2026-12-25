package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.AssignmentStudentQueries;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.application.videolesson.support.MyVideoAssignments;
import io.trellis.learningcontent.application.videolesson.support.RosterSheets;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** The students of one of the caller's assignments by name, a page at a time. */
@Service
@RequiredArgsConstructor
public class ListAssignmentStudentsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final VideoAssignmentLoader assignments;
  private final MyVideoAssignments lessons;
  private final AssignmentRoster roster;
  private final RosterSheets sheets;
  private final AssignmentStudentQueries studentQueries;
  private final UserDisplayNames displayNames;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.students")
  public CursorPage<RosterStudentView> execute(
      final RequestContext ctx,
      final String id,
      final String q,
      final RosterStatus status,
      final int first,
      final String after) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    final Map<Long, AssignedStudent> students =
        roster
            .studentsOf(List.of(assignment), DatabaseInstants.now(clock))
            .get(assignment.id())
            .stream()
            .collect(Collectors.toMap(AssignedStudent::studentId, Function.identity()));
    final Map<Long, String> names = displayNames.namesOf(students.keySet());
    final List<AssignmentStudentQueries.Seat> seats =
        students.values().stream()
            .map(
                student ->
                    new AssignmentStudentQueries.Seat(
                        student.studentId(),
                        SearchText.of(names.getOrDefault(student.studentId(), "")),
                        student.status()))
            .toList();
    final String text = q == null || q.isBlank() ? null : SearchText.of(q);

    final CursorPage<Long> page =
        studentQueries.page(seats, text, status, after, Math.clamp(first, 1, MAX_FIRST));
    return new CursorPage<>(
        sheets.rows(
            assignment,
            lessons.contentOf(assignment).keyCueIndexes(),
            page.items().stream().map(students::get).toList()),
        page.nextCursor(),
        page.hasNext());
  }
}
