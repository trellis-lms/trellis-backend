package io.trellis.learningcontent.application.course.mapper;

import io.trellis.learningcontent.application.course.view.CourseListItemView;
import io.trellis.learningcontent.application.course.view.CourseView;
import io.trellis.learningcontent.application.course.view.LearnerCourseView;
import io.trellis.learningcontent.domain.course.model.Course;

/** Maps the course aggregate to its summary and detail representations. */
public final class CourseMapper {
  private CourseMapper() {}

  public static CourseView toCourseView(final Course c) {
    return new CourseView(
        c.id().toString(),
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

  public static CourseListItemView toCourseListItemView(final Course c) {
    return new CourseListItemView(
        c.id().toString(),
        c.code().value(),
        c.details().name(),
        c.status(),
        c.createdAt(),
        c.activatedAt());
  }

  public static LearnerCourseView toLearnerCourseView(final Course c) {
    return new LearnerCourseView(
        c.id().toString(),
        c.code().value(),
        c.details().name(),
        c.details().description(),
        c.activatedAt());
  }
}
