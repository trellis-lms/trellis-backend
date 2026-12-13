package io.trellis.learningcontent.application.course.mapper;

import io.trellis.learningcontent.application.course.view.CourseSummary;
import io.trellis.learningcontent.application.course.view.CourseView;
import io.trellis.learningcontent.domain.course.model.Course;

/** Maps the course aggregate to its summary and detail representations. */
public final class CourseMapper {
  private CourseMapper() {}

  public static CourseView toCourseView(final Course c) {
    return new CourseView(
        c.code().value(),
        c.details().name(),
        c.details().description(),
        c.status(),
        c.version(),
        c.createdAt(),
        c.updatedAt(),
        c.activatedAt(),
        c.archivedAt());
  }

  public static CourseSummary toCourseSummary(final Course c) {
    return new CourseSummary(
        c.code().value(), c.details().name(), c.status(), c.createdAt(), c.activatedAt());
  }
}
