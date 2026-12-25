package io.trellis.app.platform.dto.home;

import io.trellis.learningcontent.api.HomeLesson;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param running running video lessons, of which {@code items} are the first
 * @param overdueStudents students past a due date in them
 */
public record TeacherLessonsBlock(
    long running, long overdueStudents, @NotNull List<HomeLesson> items) {}
