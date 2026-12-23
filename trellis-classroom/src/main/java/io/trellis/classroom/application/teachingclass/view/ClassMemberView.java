package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One stay of a student in a class, as the teacher sees it.
 *
 * @param studentId the student's account id, for the remove command; never shown
 * @param removedAt null while the student is a member
 */
public record ClassMemberView(
    @NotNull String studentId,
    @NotNull String name,
    @NotNull Instant joinedAt,
    Instant removedAt) {}
