package io.trellis.app.platform.application.usecase.home;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.mapper.HomeMapper;
import io.trellis.app.platform.application.support.HomeBlocks;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.app.platform.dto.home.HomeBlock;
import io.trellis.app.platform.dto.home.LearnerAssignmentsBlock;
import io.trellis.app.platform.dto.home.LearnerClassesBlock;
import io.trellis.app.platform.dto.home.LearnerHomeView;
import io.trellis.app.platform.dto.home.LearnerResultsBlock;
import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.StudentResultHome;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.LearnerLessonCounts;
import io.trellis.learningcontent.api.LearnerStudyHome;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The caller's student home over every module, in a number of queries that does not grow with their
 * classes or work. Every block is read for the caller only, and fails alone.
 */
@Service
@RequiredArgsConstructor
public class GetLearnerHomeUseCase {
  static final int TO_DO_LIMIT = 5;
  static final int UPCOMING_LIMIT = 3;
  static final int RESULTS_LIMIT = 4;
  static final int CLASSES_LIMIT = 20;
  static final int DUE_CARDS_LIMIT = 5;
  static final int RECENT_VIDEOS_LIMIT = 4;
  // Far past what one student has open at once; it only bounds the read behind the class badges.
  private static final int TO_DO_READ_MAX = 500;

  private final HomeBlocks blocks;
  private final List<AssignmentFeed> feeds;
  private final LearnerLessonCounts lessonCounts;
  private final StudentResultHome resultHome;
  private final LearnerStudyHome studyHome;
  private final ClassRoster classRoster;
  private final UserDisplayNames displayNames;

  private record Line(AssignmentKind kind, String id) {}

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Observed(name = "home.learner")
  public LearnerHomeView execute(final RequestContext ctx) {
    final Long studentId = MyUserId.of(ctx);
    final AtomicReference<Map<String, Long>> toDoByClass = new AtomicReference<>();
    final HomeBlock<LearnerAssignmentsBlock> assignments =
        blocks.read("learner.assignments", () -> assignmentsOf(studentId, toDoByClass));
    final HomeBlock<LearnerResultsBlock> results =
        blocks.read(
            AssessmentFeatureFlags.EXAMS,
            "learner.results",
            () -> HomeMapper.toLearnerResultsBlock(resultHome.summaryOf(studentId, RESULTS_LIMIT)));

    return new LearnerHomeView(
        assignments,
        results,
        blocks.read(
            ClassroomFeatureFlags.CLASSES,
            "learner.classes",
            () -> classesOf(studentId, toDoByClass.get())),
        blocks.read(
            AssessmentFeatureFlags.MY_LEARNING,
            "learner.review",
            () -> studyHome.reviewOf(ctx, DUE_CARDS_LIMIT)),
        blocks.read(
            AssessmentFeatureFlags.MY_LEARNING, "learner.streak", () -> studyHome.streakOf(ctx)),
        blocks.read("learner.videos", () -> studyHome.videosOf(ctx, RECENT_VIDEOS_LIMIT)),
        blocks.read("learner.study-time", () -> studyHome.studyTimeOf(ctx)));
  }

  private LearnerAssignmentsBlock assignmentsOf(
      final Long studentId, final AtomicReference<Map<String, Long>> toDoByClass) {
    final Map<AssignmentGroup, Long> counts =
        feeds.stream()
            .flatMap(feed -> feed.countsOf(studentId).entrySet().stream())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Long::sum));
    final List<AssignmentPlace> toDo = placesOf(studentId, AssignmentGroup.TO_DO, TO_DO_READ_MAX);
    final List<AssignmentPlace> upcoming =
        placesOf(studentId, AssignmentGroup.UPCOMING, UPCOMING_LIMIT);
    final Map<Line, AssignmentItem> lines =
        linesOf(studentId, Stream.concat(toDo.stream(), upcoming.stream()).toList());
    final List<AssignmentItem> toDoItems = itemsOf(toDo, lines);

    toDoByClass.set(
        toDoItems.stream()
            .filter(item -> item.classId() != null)
            .collect(Collectors.groupingBy(AssignmentItem::classId, Collectors.counting())));

    return new LearnerAssignmentsBlock(
        counts.getOrDefault(AssignmentGroup.TO_DO, 0L),
        toDoItems.stream().limit(TO_DO_LIMIT).toList(),
        counts.getOrDefault(AssignmentGroup.UPCOMING, 0L),
        itemsOf(upcoming, lines),
        lessonCounts.completedBy(studentId));
  }

  private List<AssignmentPlace> placesOf(
      final Long studentId, final AssignmentGroup group, final int limit) {
    return feeds.stream()
        .flatMap(feed -> feed.placesOf(studentId, group, null, limit).stream())
        .sorted(AssignmentPlace.ORDER)
        .limit(limit)
        .toList();
  }

  private Map<Line, AssignmentItem> linesOf(
      final Long studentId, final List<AssignmentPlace> places) {
    return feeds.stream()
        .flatMap(
            feed -> {
              final List<Long> ids =
                  places.stream()
                      .filter(place -> place.kind() == feed.kind())
                      .map(AssignmentPlace::id)
                      .toList();
              return ids.isEmpty()
                  ? Stream.<AssignmentItem>empty()
                  : feed.itemsOf(studentId, ids).stream();
            })
        .collect(Collectors.toMap(item -> new Line(item.kind(), item.id()), Function.identity()));
  }

  private static List<AssignmentItem> itemsOf(
      final List<AssignmentPlace> places, final Map<Line, AssignmentItem> lines) {
    return places.stream()
        .map(place -> lines.get(new Line(place.kind(), String.valueOf(place.id()))))
        .filter(Objects::nonNull)
        .toList();
  }

  private LearnerClassesBlock classesOf(final Long studentId, final Map<String, Long> toDoByClass) {
    final List<ClassMembership> memberships = classRoster.activeClassesOf(List.of(studentId));
    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).toList());
    final Map<Long, String> teachers =
        displayNames.namesOf(heads.values().stream().map(ClassHead::ownerId).distinct().toList());

    return new LearnerClassesBlock(
        memberships.size(),
        memberships.stream()
            .sorted(
                Comparator.comparing((ClassMembership m) -> heads.get(m.classId()).archived())
                    .thenComparing(ClassMembership::joinedAt)
                    .thenComparing(ClassMembership::classId))
            .limit(CLASSES_LIMIT)
            .map(
                membership -> {
                  final ClassHead head = heads.get(membership.classId());
                  return HomeMapper.toLearnerClass(
                      head,
                      teachers.getOrDefault(head.ownerId(), ""),
                      toDoByClass == null
                          ? null
                          : toDoByClass.getOrDefault(String.valueOf(head.classId()), 0L));
                })
            .toList());
  }
}
