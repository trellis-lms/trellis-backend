package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of review beyond the learner's own. {@link #RECORD_TOPIC} is held by the {@code
 * word-topic-worker} role.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class ReviewPermissions {
  /** Record the topic a saved word was sorted into (the worker's write). */
  public static final String RECORD_TOPIC = "review-topic:record";

  private ReviewPermissions() {}
}
