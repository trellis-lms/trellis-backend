package io.trellis.learningcontent.api;

/**
 * @param days study days in a row, up to today or yesterday
 * @param studiedToday whether today's study day already counts
 */
public record HomeStreak(int days, boolean studiedToday) {}
