package io.trellis.assessment.domain.attempt.model;

/** The login session and browser of one request on a paper; either may be unknown, as null. */
public record AttemptWriter(Long sessionId, String deviceHash) {}
