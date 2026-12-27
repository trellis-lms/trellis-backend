package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One device conflict, rebind or recovery. It never carries a session or a device.
 *
 * @param id the row's key, for a list
 * @param studentId whose paper it is; null for a guest
 * @param classNames the student's classes that were given the round
 * @param actorName who allowed a recovery, else null
 * @param reason why a recovery was allowed, else null
 */
public record DeviceEventView(
    @NotNull String id,
    @NotNull Instant at,
    @NotNull DeviceEventKind kind,
    String studentId,
    @NotNull Boolean guest,
    @NotNull String personName,
    @NotNull String roundId,
    @NotNull String roundName,
    @NotNull List<String> classNames,
    String actorName,
    String reason) {}
