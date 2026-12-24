package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonQueries;
import io.trellis.learningcontent.application.videolesson.support.LessonOverviews;
import io.trellis.learningcontent.application.videolesson.support.LessonOwners;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.LessonOverview;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatusFilter;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The teacher's list. The database filters, orders and cuts the page; what it cannot know from this
 * module's tables, matching class names and overdue students, is resolved first and passed in. The
 * figures are then read for the lessons of the page only, one batch each.
 */
@Service
@RequiredArgsConstructor
public class ListVideoLessonsUseCase {
  private final VideoLessonQueries queries;
  private final VideoAssignmentRepository assignmentRepository;
  private final LessonOverviews overviews;
  private final ClassRoster classRoster;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-lesson.list")
  public CursorPage<VideoLessonCardView> execute(
      final RequestContext ctx, final VideoLessonFilter filter) {
    final long ownerId = LessonOwners.ownerId(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final CursorPage<VideoLesson> page =
        queries.page(
            ownerId,
            filter,
            classesNamed(ownerId, filter.query()),
            filter.status() == LessonStatusFilter.OVERDUE
                ? overviews.overdueLessonsOf(ownerId, now)
                : List.of(),
            now);

    final LessonOverviews.Given given =
        overviews.givenFor(page.items().stream().map(VideoLesson::id).toList(), now);
    final Map<Long, ClassHead> heads =
        classRoster.classes(
            given.assignments().stream()
                .flatMap(assignment -> assignment.classIds().stream())
                .distinct()
                .toList());
    final Map<Long, LessonOverview> byLesson =
        overviews.of(page.items(), given, now).stream()
            .collect(Collectors.toMap(overview -> overview.lesson().id(), Function.identity()));

    return page.map(
        lesson -> VideoLessonMapper.toVideoLessonCardView(byLesson.get(lesson.id()), heads));
  }

  /** The classes the teacher gave lessons to whose name contains the text. */
  private List<Long> classesNamed(final long ownerId, final String query) {
    final String needle = query == null ? "" : SearchText.of(query);
    if (needle.isEmpty()) {
      return List.of();
    }
    return classRoster.classes(assignmentRepository.classIdsGivenBy(ownerId)).values().stream()
        .filter(head -> SearchText.of(head.name()).contains(needle))
        .map(ClassHead::classId)
        .toList();
  }
}
