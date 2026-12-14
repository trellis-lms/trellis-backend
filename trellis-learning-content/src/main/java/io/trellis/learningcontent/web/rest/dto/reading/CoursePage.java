package io.trellis.learningcontent.web.rest.dto.reading;

import io.trellis.learningcontent.application.course.view.CourseListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of courses. Pass {@code nextCursor} as {@code after} to get the next page; it is
 * null exactly when {@code hasNext} is false.
 */
public record CoursePage(
    @NotNull List<CourseListItemView> items, String nextCursor, @NotNull boolean hasNext) {}
