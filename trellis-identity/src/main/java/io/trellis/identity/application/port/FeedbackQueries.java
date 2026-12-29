package io.trellis.identity.application.port;

import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.view.AdminFeedback;
import java.util.Optional;

/** Reads feedback together with who sent it. */
public interface FeedbackQueries {
  /** Newest first. */
  CursorPage<AdminFeedback> page(FeedbackFilter filter, String after, int limit);

  Optional<AdminFeedback> find(Long id);
}
