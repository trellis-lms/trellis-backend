package io.trellis.learningcontent.domain.video.value;

/** How the sorting worker's last attempt at a video ended. */
public enum VideoSortOutcome {
  /** The topic and the kind each led clearly. */
  SORTED,
  /** At least one of them is only the closest answer: worth an admin's look. */
  GUESSED,
  /** No title and no usable speech, so nothing to guess from. */
  NOT_SORTABLE,
  /** The attempt ended in an error. */
  FAILED
}
