package io.trellis.learningcontent.application.course.usecase.learning;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.common.preview.PreviewLens;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.CourseStatus;
import io.trellis.learningcontent.api.error.CourseErrors;
import io.trellis.learningcontent.application.course.mapper.CourseMapper;
import io.trellis.learningcontent.application.course.port.CourseRepository;
import io.trellis.learningcontent.application.course.support.CourseAccess;
import io.trellis.learningcontent.application.course.view.LearnerCourseView;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.learningcontent.domain.course.value.CourseCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads one course the way a learner sees it. A real learner sees {@code ACTIVE} courses only. A
 * request under an audience preview sees the previewed course in the state the lens asks for:
 * {@code DRAFT} the current state, {@code PUBLISHED} what a learner would get, which is the course
 * while it is active and nothing otherwise (a course has no separate published snapshot yet, so a
 * never-published or archived one has no published state to show).
 *
 * <p>Anything the caller may not read, and any state it may not see, answers 404 and never 403, so
 * a draft's existence is not revealed. The check is {@link CourseAccess#canRead} at the course
 * scope, so under a lens on another course it is denied by the lens itself.
 */
@Service
@RequiredArgsConstructor
public class GetLearnerCourseUseCase {
  private final CourseRepository courseRepository;
  private final CourseAccess courseAccess;

  @SecurityAudited(value = SecurityAction.COURSE_ACCESS, recordSuccess = false)
  @Transactional(readOnly = true)
  @Observed(name = "course.learner.get")
  public LearnerCourseView execute(final RequestContext ctx, final String code) {
    final CourseCode courseCode = CourseCode.parseOrNotFound(code);
    final Course course =
        courseRepository
            .findByCode(courseCode)
            .orElseThrow(() -> CourseErrors.notFound(courseCode.value()));

    final boolean readable = courseAccess.canRead(ctx, course);
    if (!readable || !isShownTo(ctx, course)) {
      throw CourseErrors.notFound(courseCode.value());
    }
    return CourseMapper.toLearnerCourseView(course);
  }

  private static boolean isShownTo(final RequestContext ctx, final Course course) {
    final boolean active = course.status() == CourseStatus.ACTIVE;
    return ctx.preview()
        .map(PreviewLens::contentVersion)
        .map(version -> version == PreviewContentVersion.DRAFT || active)
        .orElse(active);
  }
}
