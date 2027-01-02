package io.trellis.learningcontent.domain.video.model;

/**
 * One blank of a fill-in answer as the server marked it.
 *
 * @param position the blank's place among the answer's blanks, from 0
 * @param expected the words the line has there
 * @param accentSlip wrong only by its accents; derived when graded, not stored
 */
public record PracticeBlank(
    int position,
    int start,
    int end,
    String expected,
    String typed,
    boolean correct,
    boolean accentSlip) {}
