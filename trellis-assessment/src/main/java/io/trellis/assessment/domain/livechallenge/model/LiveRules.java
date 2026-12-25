package io.trellis.assessment.domain.livechallenge.model;

/** How one room is run, fixed when it is created. */
public record LiveRules(int secondsPerQuestion, boolean speedPoints, boolean showLeaderboard) {
  public static final int DEFAULT_SECONDS = 20;
  public static final int MIN_SECONDS = 5;
  public static final int MAX_SECONDS = 120;
  public static final int MAX_QUESTIONS = 50;

  /** Seats of a room: a player who dropped keeps one, a removed one frees it. */
  public static final int MAX_PLAYERS = 50;
}
