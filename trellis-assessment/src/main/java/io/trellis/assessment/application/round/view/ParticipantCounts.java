package io.trellis.assessment.application.round.view;

/**
 * @param started how many have ever started the paper
 * @param taking how many are on it now; until attempts exist, everyone who started and is neither
 *     restricted nor invalidated
 */
public record ParticipantCounts(int started, int taking) {}
