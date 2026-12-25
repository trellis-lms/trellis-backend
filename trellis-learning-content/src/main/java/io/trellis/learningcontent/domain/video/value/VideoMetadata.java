package io.trellis.learningcontent.domain.video.value;

/** What the worker read about the video itself; any field may be unknown. */
public record VideoMetadata(
    String title, String channelName, Integer durationSeconds, VideoAvailability availability) {
  public VideoMetadata(final String title, final String channelName) {
    this(title, channelName, null, VideoAvailability.UNKNOWN);
  }
}
