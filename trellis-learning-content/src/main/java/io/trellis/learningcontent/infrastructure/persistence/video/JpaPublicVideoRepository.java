package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.application.video.port.PublicVideoRepository;
import io.trellis.learningcontent.application.video.port.SortCandidateRecord;
import io.trellis.learningcontent.application.video.view.VideoSortingView;
import io.trellis.learningcontent.domain.video.value.GroupChoice;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.domain.video.value.VideoAvailability;
import io.trellis.learningcontent.domain.video.value.VideoGroups;
import io.trellis.learningcontent.domain.video.value.VideoSortOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Implements {@link PublicVideoRepository} over {@code video_source}: every change is one native
 * statement, so claims and visibility need no read first.
 */
@Repository
@RequiredArgsConstructor
class JpaPublicVideoRepository implements PublicVideoRepository {
  private final PublicVideoJpaRepository videos;
  private final JsonMapper json;

  @Override
  public void offerTranscript(
      final long videoSourceId,
      final long transcriptId,
      final boolean translated,
      final Integer reportedDuration,
      final int captionedDuration,
      final SpokenLanguage automaticLanguage,
      final Instant now) {
    videos.offerTranscript(
        videoSourceId,
        transcriptId,
        translated,
        reportedDuration,
        captionedDuration,
        value(automaticLanguage),
        now);
  }

  @Override
  public Optional<SortCandidateRecord> claimSortRequest(
      final long videoSourceId, final Instant now) {
    return videos.claimSortRequest(videoSourceId, now).stream()
        .map(JpaPublicVideoRepository::toRecord)
        .findFirst();
  }

  @Override
  public List<SortCandidateRecord> claimPendingSortRequests(final int limit, final Instant now) {
    return videos.claimPendingSortRequests(limit, now).stream()
        .map(JpaPublicVideoRepository::toRecord)
        .toList();
  }

  @Override
  public List<String> claimAvailabilityRechecks(
      final Instant listedBefore,
      final Instant unlistedBefore,
      final int limit,
      final Instant now) {
    return videos.claimAvailabilityRechecks(listedBefore, unlistedBefore, limit, now);
  }

  @Override
  public boolean recordAvailability(
      final YoutubeVideoId videoId, final VideoAvailability availability) {
    return videos.recordAvailability(
            videoId.value(),
            availability.privacy() == null ? null : availability.privacy().name(),
            availability.embeddable(),
            availability.ageRestricted())
        > 0;
  }

  @Override
  public boolean deferAvailability(final YoutubeVideoId videoId, final Instant dueAt) {
    return videos.deferAvailability(videoId.value(), dueAt) > 0;
  }

  @Override
  public boolean setVisibility(
      final YoutubeVideoId videoId, final boolean hidden, final String reason, final Instant now) {
    return videos.setVisibility(videoId.value(), hidden, reason, now) > 0;
  }

  @Override
  public boolean recordGroups(
      final YoutubeVideoId videoId,
      final VideoGroups groups,
      final VideoAvailability availability,
      final SpokenLanguage spokenLanguage,
      final VideoSortOutcome outcome,
      final SortDetail detail,
      final Instant now) {
    return videos.recordGroups(
            videoId.value(),
            name(groups.kind()),
            name(groups.topic()),
            name(groups.level()),
            name(availability.privacy()),
            availability.embeddable(),
            availability.ageRestricted(),
            value(spokenLanguage),
            name(outcome),
            write(detail),
            now)
        > 0;
  }

  @Override
  public boolean recordSortFailure(
      final YoutubeVideoId videoId, final SortDetail detail, final Instant now) {
    return videos.recordSortFailure(videoId.value(), write(detail), now) > 0;
  }

  @Override
  public Optional<SortCandidateRecord> claimResort(
      final YoutubeVideoId videoId, final Instant staleBefore, final Instant now) {
    return videos.claimResort(videoId.value(), staleBefore, now).stream()
        .map(JpaPublicVideoRepository::toRecord)
        .findFirst();
  }

  @Override
  public boolean chooseGroups(
      final YoutubeVideoId videoId, final PublicVideoTopic topic, final VideoKind kind) {
    return videos.chooseGroups(
            videoId.value(),
            topic != null,
            topic == null || topic == PublicVideoTopic.OTHER ? null : topic.name(),
            kind != null,
            name(kind))
        > 0;
  }

  @Override
  public boolean isPublic(final YoutubeVideoId videoId) {
    return videos.isPublic(videoId.value());
  }

  @Override
  public List<VideoSortingView> findSorting(
      final Collection<YoutubeVideoId> videoIds, final Instant staleBefore) {
    if (videoIds.isEmpty()) {
      return List.of();
    }
    return videos.findSorting(videoIds.stream().map(YoutubeVideoId::value).toList()).stream()
        .map(row -> toSortingView(row, staleBefore))
        .toList();
  }

  private VideoSortingView toSortingView(
      final PublicVideoJpaRepository.Sorting row, final Instant staleBefore) {
    return new VideoSortingView(
        row.getVideoId(),
        row.getOutcome() == null ? null : VideoSortOutcome.valueOf(row.getOutcome()),
        row.getDetail() == null ? null : json.readValue(row.getDetail(), SortDetail.class),
        row.getSortedAt(),
        row.getQueuedAt() != null && !row.getQueuedAt().isBefore(staleBefore),
        GroupChoice.valueOf(row.getTopicChoice()),
        GroupChoice.valueOf(row.getKindChoice()));
  }

  private String write(final SortDetail detail) {
    return detail == null ? null : json.writeValueAsString(detail);
  }

  private static String value(final SpokenLanguage language) {
    return language == null ? null : language.value();
  }

  private static String name(final Enum<?> value) {
    return value == null ? null : value.name();
  }

  private static SortCandidateRecord toRecord(final PublicVideoJpaRepository.Claimed row) {
    return new SortCandidateRecord(
        row.getVideoId(),
        row.getTranscriptId(),
        row.getTitle(),
        row.getChannelName(),
        row.getDurationSeconds(),
        row.getAvailabilityKnown());
  }
}
