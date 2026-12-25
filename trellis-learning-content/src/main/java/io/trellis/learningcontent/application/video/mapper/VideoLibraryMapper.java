package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.api.HomeDueCard;
import io.trellis.learningcontent.api.HomeVideo;
import io.trellis.learningcontent.application.video.usecase.library.ImportVideoLibraryCommand;
import io.trellis.learningcontent.application.video.usecase.library.OpenLibraryVideoCommand;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.value.ImportedLibraryVideo;
import io.trellis.learningcontent.domain.video.value.ImportedVideoNote;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.LibraryVideoDetails;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Turns library commands into the domain values the library stores. */
public final class VideoLibraryMapper {
  private VideoLibraryMapper() {}

  public static LibraryVideoDetails toLibraryVideoDetails(
      final OpenLibraryVideoCommand command, final Long transcriptId) {
    return new LibraryVideoDetails(
        new YoutubeVideoId(command.videoId()),
        command.title(),
        command.channelName(),
        command.durationSeconds(),
        LanguageCode.ofNullable(command.language()),
        transcriptId);
  }

  public static ImportedLibraryVideo toImportedLibraryVideo(
      final ImportVideoLibraryCommand.Video video, final Instant now) {
    return new ImportedLibraryVideo(
        new LibraryVideoDetails(
            new YoutubeVideoId(video.videoId()),
            video.title(),
            video.channelName(),
            video.durationSeconds(),
            LanguageCode.ofNullable(video.language()),
            null),
        notAfter(video.lastOpenedAt(), now));
  }

  public static ImportedVideoNote toImportedVideoNote(
      final ImportVideoLibraryCommand.Note note, final Instant now) {
    return new ImportedVideoNote(
        new YoutubeVideoId(note.videoId()),
        note.atMs(),
        note.body(),
        notAfter(note.createdAt(), now));
  }

  // A browser clock ahead of the server's must not pin a video to the top of the list.
  private static Instant notAfter(final Instant claimed, final Instant now) {
    final Instant bounded = claimed.isAfter(now) ? now : claimed;
    return bounded.truncatedTo(ChronoUnit.MICROS);
  }

  public static HomeVideo toHomeVideo(final LibraryVideoView video) {
    return new HomeVideo(
        video.videoId(),
        video.title(),
        video.channelName(),
        video.durationSeconds(),
        video.language(),
        video.transcriptId(),
        video.resumePositionMs(),
        video.lastOpenedAt());
  }

  public static HomeDueCard toHomeDueCard(final ReviewCard card) {
    return new HomeDueCard(String.valueOf(card.id()), card.cardType().name(), card.surface());
  }
}
