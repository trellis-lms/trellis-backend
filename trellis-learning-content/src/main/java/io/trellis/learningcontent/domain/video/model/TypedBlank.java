package io.trellis.learningcontent.domain.video.model;

/**
 * What a learner typed for one blank of a line: the blank is {@code [start, end)} of the line, in
 * UTF-16 units, as the page hid it.
 */
public record TypedBlank(int start, int end, String typed) {}
