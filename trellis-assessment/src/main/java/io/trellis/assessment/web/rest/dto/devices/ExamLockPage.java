package io.trellis.assessment.web.rest.dto.devices;

import io.trellis.assessment.application.attempt.view.ExamLockView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ExamLockPage(@NotNull List<ExamLockView> items, String nextCursor, boolean hasNext) {}
