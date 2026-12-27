package io.trellis.learningcontent.api.dto;

/** One line of the change history. */
public enum CaptionChangeKind {
  ENABLED,
  DISABLED,
  MOVED,
  LIMITED,
  KEY_SAVED,
  KEY_REMOVED,
  /** The daily number of new transcripts per person. */
  REQUEST_LIMIT
}
