package io.trellis.assessment.domain.round.model;

/** What happened to a round, as its history records it. */
public enum RoundAction {
  CREATED,
  UPDATED,
  SCHEDULED,
  OPENED,
  CLOSED,
  CANCELLED,
  ARCHIVED,
  RESTRICTED,
  RESTORED,
  ALIAS_CHANGED,
  REMINDED,
  GRADED,
  RELEASED,
  INVALIDATED,
  LINK_ENABLED,
  LINK_DISABLED,
  LINK_REPLACED,
  GUEST_DETAILS_CLEARED
}
