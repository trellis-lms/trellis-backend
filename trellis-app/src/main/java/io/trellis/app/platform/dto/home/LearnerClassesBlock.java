package io.trellis.app.platform.dto.home;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param total classes the student is in, of which {@code items} are listed, archived ones last
 */
public record LearnerClassesBlock(long total, @NotNull List<LearnerClass> items) {}
