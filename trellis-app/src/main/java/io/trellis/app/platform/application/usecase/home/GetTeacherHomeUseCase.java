package io.trellis.app.platform.application.usecase.home;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.mapper.HomeMapper;
import io.trellis.app.platform.application.support.HomeBlocks;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.app.platform.dto.home.HomeBlock;
import io.trellis.app.platform.dto.home.TeacherClassesBlock;
import io.trellis.app.platform.dto.home.TeacherHomeView;
import io.trellis.app.platform.dto.home.TeacherLessonsBlock;
import io.trellis.app.platform.dto.home.TeacherRoundsBlock;
import io.trellis.assessment.api.TeacherExamHome;
import io.trellis.assessment.api.TeacherExamSummary;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.TeacherLessonHome;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The caller's teaching home over every module, in a number of queries that does not grow with
 * their classes, rounds or lessons. Every block is read for the caller's own things only.
 */
@Service
@RequiredArgsConstructor
public class GetTeacherHomeUseCase {
  static final int ROUNDS_LIMIT = 5;
  static final int LESSONS_LIMIT = 4;
  static final int CLASSES_LIMIT = 20;

  private final HomeBlocks blocks;
  private final TeacherExamHome examHome;
  private final TeacherLessonHome lessonHome;
  private final ClassRoster classRoster;

  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Observed(name = "home.teacher")
  public TeacherHomeView execute(final RequestContext ctx) {
    final Long teacherId = MyUserId.of(ctx);
    final AtomicReference<Map<Long, Long>> toGradeByClass = new AtomicReference<>();
    final HomeBlock<TeacherRoundsBlock> rounds =
        blocks.read(
            AssessmentFeatureFlags.EXAMS,
            "teacher.rounds",
            () -> {
              final TeacherExamSummary summary = examHome.summaryOf(teacherId, ROUNDS_LIMIT);
              toGradeByClass.set(summary.toGradeByClass());
              return HomeMapper.toTeacherRoundsBlock(summary);
            });
    final HomeBlock<TeacherLessonsBlock> lessons =
        blocks.read(
            "teacher.lessons",
            () -> HomeMapper.toTeacherLessonsBlock(lessonHome.summaryOf(teacherId, LESSONS_LIMIT)));
    final HomeBlock<TeacherClassesBlock> classes =
        blocks.read(
            ClassroomFeatureFlags.CLASSES,
            "teacher.classes",
            () -> classesOf(teacherId, toGradeByClass.get()));

    return new TeacherHomeView(rounds, lessons, classes);
  }

  private TeacherClassesBlock classesOf(
      final Long teacherId, final Map<Long, Long> toGradeByClass) {
    final List<ClassHead> open =
        classRoster.ownedBy(teacherId).stream().filter(head -> !head.archived()).toList();
    final List<ClassMembership> members =
        classRoster.activeMembersOf(open.stream().map(ClassHead::classId).toList());
    final Map<Long, Long> sizes =
        members.stream()
            .collect(Collectors.groupingBy(ClassMembership::classId, Collectors.counting()));

    return new TeacherClassesBlock(
        open.size(),
        members.stream().map(ClassMembership::studentId).distinct().count(),
        open.stream()
            .limit(CLASSES_LIMIT)
            .map(
                head ->
                    HomeMapper.toTeacherClass(
                        head,
                        sizes.getOrDefault(head.classId(), 0L).intValue(),
                        toGradeByClass == null
                            ? null
                            : toGradeByClass.getOrDefault(head.classId(), 0L)))
            .toList());
  }
}
