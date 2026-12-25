package io.trellis.learningcontent.api;

/**
 * @param minutesToday minutes of video watched and cards answered on today's study day
 * @param goalMinutes the learner's daily goal
 */
public record HomeStudyTime(int minutesToday, int goalMinutes) {}
