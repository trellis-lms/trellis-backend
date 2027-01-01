package io.trellis.identity.application.view;

/** What deleting an account did. */
public enum AccountDeletion {
  /** Nothing was left: it never signed in and owned nothing. */
  DELETED,
  /** The row stays without what identifies the person, for records that point at it. */
  ANONYMISED
}
