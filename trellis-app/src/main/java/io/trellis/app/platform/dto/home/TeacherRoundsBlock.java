package io.trellis.app.platform.dto.home;

import io.trellis.assessment.api.HomeRound;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param toGrade papers waiting for marking
 * @param live rounds scheduled or open
 * @param total rounds needing attention, of which {@code items} are the first
 */
public record TeacherRoundsBlock(
    long toGrade, long live, long total, @NotNull List<HomeRound> items) {}
