package io.trellis.identity.application.port;

import io.trellis.common.context.RequestContext;

/**
 * Whether the caller teaches. The permission that says so belongs to the module that owns teaching
 * content, which identity does not depend on, so the application supplies the answer.
 */
public interface TeachingAccess {
  boolean isTeacher(RequestContext ctx);
}
