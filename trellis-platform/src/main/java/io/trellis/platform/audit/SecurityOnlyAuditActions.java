package io.trellis.platform.audit;

import java.util.Set;

/**
 * Actions a module records on its own, such as a session renewing itself, that the activity trail
 * must not list: the security trail already has them, and they would bury what people did.
 */
@FunctionalInterface
public interface SecurityOnlyAuditActions {
  Set<String> actions();
}
