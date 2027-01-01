package io.trellis.learningcontent.domain.video.value;

import java.util.List;

/**
 * What explains a sorting outcome; each part is there only where it says something.
 *
 * @param topics the leading topics, best first, and {@code kinds} the leading kinds
 * @param topicMargin the lead the first topic needs to be sure, and {@code kindMargin} the one a
 *     kind needs
 * @param characters how much speech there was to read
 * @param titleOnly the speech was too little, so the title and channel alone were read
 * @param errorClass the type of the error that ended a failed attempt; never its message
 */
public record SortDetail(
    List<SortScore> topics,
    List<SortScore> kinds,
    Double topicMargin,
    Double kindMargin,
    Integer characters,
    Boolean titleOnly,
    String errorClass) {
  /** A class name, so that no message, address or key fits in. */
  public static final String ERROR_CLASS_PATTERN = "[A-Za-z0-9_.]+";

  public static SortDetail failure(final String errorClass) {
    return new SortDetail(null, null, null, null, null, null, errorClass);
  }
}
