package io.trellis.assessment.web.rest.dto.rounds;

/**
 * @param confirmRunning close although students are still taking it
 */
public record CloseRoundRequest(String reason, Boolean confirmRunning) {}
