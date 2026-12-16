package io.trellis.assessment.domain.model;

/** The part of a video an item is about, in milliseconds from the start of the video. */
public record MediaAnchor(String videoId, long startMs, long endMs) {}
