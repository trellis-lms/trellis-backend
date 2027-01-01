package io.trellis.assessment.domain.selfstudy.model;

/**
 * What the learner asked a mock exam to be.
 *
 * @param questionCount how many questions at most; null for all of them
 * @param timeLimitMinutes null for no clock
 * @param shuffle a random choice of questions in random order, not the set's first ones
 * @param onlyWrong only the questions whose latest turn was a miss
 * @param retryOf the attempt whose wrong answers are asked again; null for a fresh exam
 */
public record MockSettings(
    Integer questionCount,
    Integer timeLimitMinutes,
    boolean shuffle,
    boolean onlyWrong,
    String retryOf) {}
