package io.trellis.assessment.api.security;

/** Names of the rate-limit policies of the Assessment module. */
public final class AssessmentRateLimitPolicies {
  /** Every write of a bank, question or exam, per signed-in actor. */
  public static final String WRITE = "assessment.write";

  /** Sharing an exam, per signed-in actor: each try names one address. */
  public static final String SHARE = "assessment.share";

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

  /** Reading what is behind a link's code, per address. */
  public static final String LINK_LOOKUP = "assessment.link-lookup";

  /** Creating a guest, per address. */
  public static final String GUEST_CREATE = "assessment.guest-create";

  /** Every write of a guest's attempt, per guest key; many guests share one address. */
  public static final String GUEST_WRITE = "assessment.guest-write";

  private AssessmentRateLimitPolicies() {}
}
