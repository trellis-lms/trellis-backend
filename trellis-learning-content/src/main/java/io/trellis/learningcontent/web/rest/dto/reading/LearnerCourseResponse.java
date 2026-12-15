package io.trellis.learningcontent.web.rest.dto.reading;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * A course as a learner reads it. Learner-visible fields only; the manage view is {@code
 * CourseView}.
 *
 * @param activatedAt first activation; null while the course has never been published, which only a
 *     draft preview shows
 */
public record LearnerCourseResponse(
    @NotNull String id,
    @NotNull String code,
    @NotNull String name,
    @NotNull String description,
    Instant activatedAt) {}
