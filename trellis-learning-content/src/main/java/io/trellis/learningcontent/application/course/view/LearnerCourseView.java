package io.trellis.learningcontent.application.course.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * What a learner sees of a course: the content they study and nothing that manages it. There is no
 * owner, status, version (the ETag of the manage view) or archive date, so adding a manage-only
 * field to {@link CourseView} can never leak through this type.
 *
 * @param id canonical decimal resource ID
 * @param code public identifier, {@code CO-XXXX-XXXX-XXXX}
 * @param activatedAt first activation; null while the course has never been published, which only a
 *     draft preview shows
 */
public record LearnerCourseView(
    @NotNull String id,
    @NotNull String code,
    @NotNull String name,
    @NotNull String description,
    Instant activatedAt) {}
