package io.trellis.learningcontent.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.course.view.CourseListItemView;
import io.trellis.learningcontent.application.course.view.LearnerCourseView;
import io.trellis.learningcontent.web.rest.dto.reading.CoursePage;
import io.trellis.learningcontent.web.rest.dto.reading.LearnerCourseResponse;

public final class CourseResponseMapper {
  private CourseResponseMapper() {}

  public static CoursePage toCoursePage(final CursorPage<CourseListItemView> page) {
    return new CoursePage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static LearnerCourseResponse toLearnerCourseResponse(final LearnerCourseView view) {
    return new LearnerCourseResponse(
        view.id(), view.code(), view.name(), view.description(), view.activatedAt());
  }
}
