package io.trellis.identity.application.view;

/** Where the caller stands with the teaching role. */
public enum TeachingStatus {
  /** Already teaches. */
  TEACHING,
  /** May start now. */
  AVAILABLE,
  /** People cannot start by themselves here; an administrator can give the role. */
  SWITCHED_OFF,
  /** An administrator removed the role; only an administrator gives it back. */
  REMOVED
}
