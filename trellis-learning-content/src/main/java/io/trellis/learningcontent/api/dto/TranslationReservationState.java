package io.trellis.learningcontent.api.dto;

/** Where one booking of characters stands. It leaves {@code RESERVED} once. */
public enum TranslationReservationState {
  /** Booked, the request's fate not yet told. */
  RESERVED,
  /** The request was sent, so it counts as spent. */
  SETTLED,
  /** The request never left, so the characters are free again. */
  RELEASED
}
