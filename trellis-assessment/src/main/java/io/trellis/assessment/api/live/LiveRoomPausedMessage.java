package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * {@code room.paused}: the automatic move to the next question was held or released. {@code nextAt}
 * is when the room moves by itself, absent while held or outside a reveal.
 */
public record LiveRoomPausedMessage(@NotNull boolean paused, Instant nextAt) {}
