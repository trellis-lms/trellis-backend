package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.dto.CourseStatus;
import io.trellis.learningcontent.api.error.CourseErrorCode;
import io.trellis.learningcontent.api.security.CourseRateLimitPolicies;
import io.trellis.learningcontent.application.course.usecase.authoring.CreateCourseUseCase;
import io.trellis.learningcontent.application.course.usecase.authoring.UpdateCourseUseCase;
import io.trellis.learningcontent.application.course.usecase.publishing.ActivateCourseUseCase;
import io.trellis.learningcontent.application.course.usecase.publishing.ArchiveCourseUseCase;
import io.trellis.learningcontent.application.course.usecase.reading.GetCourseUseCase;
import io.trellis.learningcontent.application.course.usecase.reading.ListCoursesQuery;
import io.trellis.learningcontent.application.course.usecase.reading.ListCoursesUseCase;
import io.trellis.learningcontent.application.course.view.CourseView;
import io.trellis.learningcontent.web.rest.dto.authoring.CourseDetailsRequest;
import io.trellis.learningcontent.web.rest.dto.reading.CoursePage;
import io.trellis.learningcontent.web.rest.mapper.CourseResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST for commands and integrations (decision T12). Every response that carries a course carries
 * its version as {@code ETag}; {@code PUT} requires it back in {@code If-Match}. Errors are RFC
 * 7807 problems from the platform: this class throws nothing and builds no error body.
 */
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
class CourseController {
  private final CreateCourseUseCase createCourse;
  private final UpdateCourseUseCase updateCourse;
  private final ActivateCourseUseCase activateCourse;
  private final ArchiveCourseUseCase archiveCourse;
  private final GetCourseUseCase getCourse;
  private final ListCoursesUseCase listCourses;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = CourseRateLimitPolicies.CREATE)
  public ResponseEntity<CourseView> createCourse(
      RequestContext ctx, @Valid @RequestBody CourseDetailsRequest request) {
    CourseView created = createCourse.execute(ctx, request.toDetails());
    final String createdPath =
        ServletUriComponentsBuilder.fromCurrentRequestUri()
            .pathSegment(created.code())
            .build()
            .getPath();
    final URI location = URI.create(createdPath);

    return ResponseEntity.created(location).eTag(VersionETags.of(created.version())).body(created);
  }

  @GetMapping
  CoursePage listCourses(
      RequestContext ctx,
      @RequestParam(defaultValue = "" + ListCoursesQuery.DEFAULT_FIRST) int first,
      @RequestParam(required = false) String after,
      @RequestParam(required = false) CourseStatus status,
      @RequestParam(required = false) String query) {
    return CourseResponseMapper.toCoursePage(
        listCourses.execute(ctx, new ListCoursesQuery(first, after, status, query)));
  }

  @GetMapping("/{code}")
  ResponseEntity<CourseView> getCourse(RequestContext ctx, @PathVariable String code) {
    return withETag(getCourse.execute(ctx, code));
  }

  @PutMapping("/{code}")
  ResponseEntity<CourseView> updateCourse(
      RequestContext ctx,
      @PathVariable String code,
      @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch,
      @Valid @RequestBody CourseDetailsRequest request) {
    return withETag(
        updateCourse.execute(
            ctx,
            code,
            VersionETags.parse(ifMatch, CourseErrorCode.COURSE_INVALID_PRECONDITION),
            request.toDetails()));
  }

  @PostMapping("/{code}/activate")
  ResponseEntity<CourseView> activateCourse(RequestContext ctx, @PathVariable String code) {
    return withETag(activateCourse.execute(ctx, code));
  }

  @PostMapping("/{code}/archive")
  ResponseEntity<CourseView> archiveCourse(RequestContext ctx, @PathVariable String code) {
    return withETag(archiveCourse.execute(ctx, code));
  }

  private static ResponseEntity<CourseView> withETag(CourseView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
