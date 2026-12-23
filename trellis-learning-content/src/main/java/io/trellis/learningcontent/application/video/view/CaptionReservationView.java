package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionReservationRefusal;
import jakarta.validation.constraints.NotNull;

/** {@code refusal} is set exactly when the call was not granted. */
public record CaptionReservationView(@NotNull boolean granted, CaptionReservationRefusal refusal) {}
