package io.trellis.assessment.application.livechallenge.port;

import io.trellis.assessment.api.dto.LiveChallengeState;

/**
 * @param ownerId set for a teacher's list only
 * @param classId one class, or null for all
 */
public record LiveChallengeFilter(
    Long ownerId, Long classId, LiveChallengeState state, int first, String after) {}
