package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.VideoAnswer;

/** The mistakes notebook, as the modules that ask questions of their own write to it. */
public interface MistakeLog {
  /** Stores the answer in the caller's transaction. */
  void record(VideoAnswer answer);
}
