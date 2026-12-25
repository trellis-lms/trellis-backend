package io.trellis.assessment.api.security;

/** Names of the rate-limit policies of the Assessment module. */
public final class AssessmentRateLimitPolicies {
  /** Every write of a bank, question or exam, per signed-in actor. */
  public static final String WRITE = "assessment.write";

  /** Every write of an exam round, per signed-in actor. */
  public static final String ROUND_WRITE = "assessment.round-write";

  /** Sending a reminder, per signed-in actor: each one rings every chosen student. */
  public static final String ROUND_REMINDER = "assessment.round-reminder";

  /** Every write of an attempt, per signed-in actor; autosave sends about one a second. */
  public static final String ATTEMPT_WRITE = "assessment.attempt-write";

  /** Downloading the gradebook, per signed-in actor: each one reads every row. */
  public static final String GRADEBOOK_EXPORT = "assessment.gradebook-export";

  /** Creating a live challenge, per signed-in actor. */
  public static final String LIVE_WRITE = "assessment.live-write";

  /** A connection ticket, per signed-in actor: every connection needs one. */
  public static final String LIVE_TICKET = "assessment.live-ticket";

  /** A student reading their live challenges, per signed-in actor. */
  public static final String LIVE_READ = "assessment.live-read";

  /** Connections opened, per address. */
  public static final String LIVE_HANDSHAKE = "assessment.live-handshake";

  private AssessmentRateLimitPolicies() {}
}
