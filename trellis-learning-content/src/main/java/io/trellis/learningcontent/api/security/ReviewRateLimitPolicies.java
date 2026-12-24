package io.trellis.learningcontent.api.security;

/** Rate-limit policy ids of the review endpoints, keyed by the signed-in actor. Reads are free. */
public final class ReviewRateLimitPolicies {
  private ReviewRateLimitPolicies() {}

  /** Answers and undos: a fast learner answers a card every few seconds. */
  public static final String ANSWER = "review-answer";

  /** Saves, un-saves, edits, card actions, topics and settings. */
  public static final String WRITE = "review-write";
}
