package io.trellis.assessment.web.rest.dto.devices;

import io.trellis.assessment.application.attempt.view.DeviceEventView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record DeviceEventPage(
    @NotNull List<DeviceEventView> items, String nextCursor, boolean hasNext) {}
