package io.trellis.assessment.api;

import java.util.List;

/**
 * What another module needs to know before it ties work to an exam round.
 *
 * @param classIds the classes it is given to; empty when it is for chosen students or reached only
 *     by link
 * @param forClasses whether whole classes get it
 * @param takesWork a draft, scheduled or open round: not closed, cancelled or archived
 */
public record RoundHead(
    Long roundId,
    Long ownerId,
    String name,
    List<Long> classIds,
    boolean forClasses,
    boolean takesWork) {}
