package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.CursorPage;

public interface TranslationProviderQueries {
  /** Saves, newest first. */
  CursorPage<TranslationProviderChangeRecord> changes(String after, int limit);
}
