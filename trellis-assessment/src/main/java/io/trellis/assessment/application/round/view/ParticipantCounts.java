package io.trellis.assessment.application.round.view;

/**
 * @param started how many have ever started the paper
 * @param taking how many have a running paper within its time and are neither restricted nor
 *     invalidated
 */
public record ParticipantCounts(int started, int taking) {}
