package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import java.util.Map;
import java.util.Set;

/**
 * Who of those asking has a seat, and why each of the others has none.
 *
 * @param seated by student id
 */
public record SeatedLivePlayers(
    Map<Long, LiveParticipant> seated,
    Map<Long, String> names,
    Set<Long> notInClass,
    Set<Long> removed,
    Set<Long> noSeat) {}
