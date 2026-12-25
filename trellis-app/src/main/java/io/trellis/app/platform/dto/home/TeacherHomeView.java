package io.trellis.app.platform.dto.home;

import jakarta.validation.constraints.NotNull;

/** The teacher's home; each block answers on its own. */
public record TeacherHomeView(
    @NotNull HomeBlock<TeacherRoundsBlock> rounds,
    @NotNull HomeBlock<TeacherLessonsBlock> lessons,
    @NotNull HomeBlock<TeacherClassesBlock> classes) {}
