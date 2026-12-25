package io.trellis.app.platform.dto.home;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param total classes not archived, of which {@code items} are the newest
 * @param students different students over all of them
 */
public record TeacherClassesBlock(long total, long students, @NotNull List<TeacherClass> items) {}
