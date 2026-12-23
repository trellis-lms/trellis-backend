package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import java.time.Instant;
import java.util.List;

/** What the worker saw: sources that rest until a time, and keys a provider refused. */
public record ReportCaptionStatusCommand(List<Rest> rests, List<RejectedKey> rejectedKeys) {
  /**
   * @param keyRevision the key that earned the rest; null for a source read without an account
   */
  public record Rest(CaptionSource source, Instant until, Long keyRevision) {}

  public record RejectedKey(CaptionProvider provider, long revision) {}
}
