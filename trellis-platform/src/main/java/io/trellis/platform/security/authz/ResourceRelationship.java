package io.trellis.platform.security.authz;

/**
 * The caller's relationship to one resource, independent of global permissions. Declared in the
 * platform so a business module can name it without depending on identity. Order is precedence: the
 * first relationship a caller holds at a scope wins.
 */
public enum ResourceRelationship {
  OWNER,
  INSTRUCTOR,
  STUDENT,
  NONE
}
