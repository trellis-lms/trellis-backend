package io.trellis.learningcontent.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.course.usecase.learning.GetLearnerCourseUseCase;
import io.trellis.learningcontent.web.rest.dto.reading.LearnerCourseResponse;
import io.trellis.learningcontent.web.rest.mapper.CourseResponseMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The learner's read model of a course: one projection for real learners and for an audience
 * preview, so the preview shows exactly what a learner would get.
 */
@RestController
@RequestMapping(LearnerCourseController.BASE)
class LearnerCourseController {
  static final String BASE = "/api/learn/courses";
  static final String BY_CODE = "/{code}";

  private final GetLearnerCourseUseCase getLearnerCourse;

  LearnerCourseController(final GetLearnerCourseUseCase getLearnerCourse) {
    this.getLearnerCourse = getLearnerCourse;
  }

  @GetMapping(BY_CODE)
  LearnerCourseResponse getCourse(final RequestContext ctx, @PathVariable final String code) {
    return CourseResponseMapper.toLearnerCourseResponse(getLearnerCourse.execute(ctx, code));
  }
}
