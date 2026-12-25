package io.trellis.assessment.domain.round.policy;

/** How many guests one round holds, so that nobody can fill it without end. */
public final class GuestPlacesPolicy {
  /** Guests who started and are not restricted; restricting one frees a place. */
  public static final int MAX_GUESTS = 500;

  private GuestPlacesPolicy() {}

  public static boolean full(final int guestsStarted) {
    return guestsStarted >= MAX_GUESTS;
  }
}
