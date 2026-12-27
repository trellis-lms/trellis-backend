package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over the public list's columns of {@code video_source} (ADR 0004). */
public interface PublicVideoJpaRepository extends JpaRepository<VideoSourceEntity, Long> {

  /** A claimed sort request. */
  interface Claimed {
    String getVideoId();

    Long getTranscriptId();

    String getTitle();

    String getChannelName();

    Integer getDurationSeconds();

    Boolean getAvailabilityKnown();
  }

  String CLAIMED_COLUMNS =
      """
      youtube_video_id AS "videoId", public_transcript_id AS "transcriptId", title,
      channel_name AS "channelName", duration_seconds AS "durationSeconds",
      (privacy IS NOT NULL AND embeddable IS NOT NULL AND age_restricted IS NOT NULL)
        AS "availabilityKnown"
      """;

  /** Unknown availability still asks: sorting is how older videos get it reported. */
  String WAITING_FOR_SORT =
      """
      sort_requested_at IS NULL AND public_transcript_id IS NOT NULL
      AND (privacy IS NULL OR privacy = 'PUBLIC')
      AND embeddable IS NOT FALSE AND age_restricted IS NOT TRUE
      AND (availability_due_at IS NULL OR availability_due_at <= :now)
      """;

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_source s
             SET public_transcript_id =
                 CASE WHEN s.public_transcript_id IS NULL
                        OR (NOT :translated AND EXISTS (
                              SELECT 1 FROM video_transcript t
                               WHERE t.id = s.public_transcript_id AND t.translate_to IS NOT NULL))
                      THEN :transcriptId ELSE s.public_transcript_id
                 END,
                 listed_at = COALESCE(s.listed_at, :now),
                 duration_seconds = COALESCE(CAST(:reportedDuration AS integer),
                                             s.duration_seconds, :captionedDuration),
                 spoken_language = COALESCE(s.spoken_language,
                                            CAST(:automaticLanguage AS varchar))
           WHERE s.id = :videoSourceId
          """,
      nativeQuery = true)
  int offerTranscript(
      @Param("videoSourceId") long videoSourceId,
      @Param("transcriptId") long transcriptId,
      @Param("translated") boolean translated,
      @Param("reportedDuration") Integer reportedDuration,
      @Param("captionedDuration") int captionedDuration,
      @Param("automaticLanguage") String automaticLanguage,
      @Param("now") Instant now);

  @Query(
      value =
          "UPDATE video_source SET sort_requested_at = :now, availability_due_at = NULL"
              + " WHERE id = :id AND "
              + WAITING_FOR_SORT
              + " RETURNING "
              + CLAIMED_COLUMNS,
      nativeQuery = true)
  List<Claimed> claimSortRequest(@Param("id") long id, @Param("now") Instant now);

  @Query(
      value =
          "UPDATE video_source SET sort_requested_at = :now, availability_due_at = NULL"
              + " WHERE id IN (SELECT id FROM video_source WHERE "
              + WAITING_FOR_SORT
              + " ORDER BY id LIMIT :limit FOR UPDATE SKIP LOCKED) RETURNING "
              + CLAIMED_COLUMNS,
      nativeQuery = true)
  List<Claimed> claimPendingSortRequests(@Param("limit") int limit, @Param("now") Instant now);

  /**
   * Every video with a reported availability comes due again, listed or not, so one hidden by a
   * wrong answer can return. A check that never came back is asked for again after the same wait,
   * and a deferred one as soon as its instant has come.
   */
  @Query(
      value =
          """
          UPDATE video_source SET sort_requested_at = :now, availability_due_at = NULL
           WHERE id IN (
             SELECT id FROM video_source
              WHERE public_transcript_id IS NOT NULL AND title IS NOT NULL
                AND privacy IS NOT NULL AND NOT hidden
                AND (availability_due_at <= :now
                     OR sort_requested_at <
                        CASE WHEN privacy = 'PUBLIC' AND embeddable AND NOT age_restricted
                             THEN CAST(:listedBefore AS timestamptz)
                             ELSE CAST(:unlistedBefore AS timestamptz)
                        END)
              ORDER BY sort_requested_at LIMIT :limit FOR UPDATE SKIP LOCKED)
          RETURNING youtube_video_id
          """,
      nativeQuery = true)
  List<String> claimAvailabilityRechecks(
      @Param("listedBefore") Instant listedBefore,
      @Param("unlistedBefore") Instant unlistedBefore,
      @Param("limit") int limit,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_source
             SET privacy = COALESCE(CAST(:privacy AS varchar), privacy),
                 embeddable = COALESCE(CAST(:embeddable AS boolean), embeddable),
                 age_restricted = COALESCE(CAST(:ageRestricted AS boolean), age_restricted)
           WHERE youtube_video_id = :videoId AND public_transcript_id IS NOT NULL
          """,
      nativeQuery = true)
  int recordAvailability(
      @Param("videoId") String videoId,
      @Param("privacy") String privacy,
      @Param("embeddable") Boolean embeddable,
      @Param("ageRestricted") Boolean ageRestricted);

  /**
   * A video still waiting for its first answer asks for sorting again, the only way it gets one.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_source
             SET availability_due_at = :dueAt,
                 sort_requested_at =
                     CASE WHEN (privacy IS NULL OR (privacy = 'PUBLIC'
                                  AND (embeddable IS NULL OR age_restricted IS NULL)))
                                AND embeddable IS NOT FALSE AND age_restricted IS NOT TRUE
                          THEN NULL
                          ELSE sort_requested_at
                     END
           WHERE youtube_video_id = :videoId AND public_transcript_id IS NOT NULL
          """,
      nativeQuery = true)
  int deferAvailability(@Param("videoId") String videoId, @Param("dueAt") Instant dueAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_source
             SET hidden = :hidden, visibility_reason = CAST(:reason AS varchar),
                 visibility_changed_at = :now
           WHERE youtube_video_id = :videoId AND public_transcript_id IS NOT NULL
          """,
      nativeQuery = true)
  int setVisibility(
      @Param("videoId") String videoId,
      @Param("hidden") boolean hidden,
      @Param("reason") String reason,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_source
             SET kind = CAST(:kind AS varchar),
                 topic = CAST(:topic AS varchar),
                 level = CAST(:level AS varchar),
                 privacy = COALESCE(CAST(:privacy AS varchar), privacy),
                 embeddable = COALESCE(CAST(:embeddable AS boolean), embeddable),
                 age_restricted = COALESCE(CAST(:ageRestricted AS boolean), age_restricted),
                 spoken_language = COALESCE(CAST(:spokenLanguage AS varchar), spoken_language)
           WHERE youtube_video_id = :videoId AND public_transcript_id IS NOT NULL
          """,
      nativeQuery = true)
  int recordGroups(
      @Param("videoId") String videoId,
      @Param("kind") String kind,
      @Param("topic") String topic,
      @Param("level") String level,
      @Param("privacy") String privacy,
      @Param("embeddable") Boolean embeddable,
      @Param("ageRestricted") Boolean ageRestricted,
      @Param("spokenLanguage") String spokenLanguage);
}
