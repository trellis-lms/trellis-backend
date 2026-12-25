package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_assignment} (ADR 0004). */
public interface VideoAssignmentJpaRepository extends JpaRepository<VideoAssignmentEntity, Long> {

  @Query(
      value = "SELECT a.* FROM video_assignment a WHERE a.id = ANY(:ids) ORDER BY a.id DESC",
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfIds(@Param("ids") Long[] ids);

  @Query(
      value = "SELECT a.* FROM video_assignment a WHERE a.owner_id = :ownerId ORDER BY a.id DESC",
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfOwner(@Param("ownerId") long ownerId);

  @Query(
      value = "SELECT a.* FROM video_assignment a WHERE a.lesson_id = :lessonId ORDER BY a.id DESC",
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfLesson(@Param("lessonId") long lessonId);

  @Query(
      value =
          "SELECT a.* FROM video_assignment a WHERE a.lesson_id = ANY(:lessonIds) ORDER BY a.id DESC",
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfLessons(@Param("lessonIds") Long[] lessonIds);

  @Query(
      value =
          """
          SELECT a.*
            FROM video_assignment a
           WHERE a.owner_id = :ownerId AND a.due_at < :now
           ORDER BY a.id DESC
          """,
      nativeQuery = true)
  List<VideoAssignmentEntity> findPastDueOfOwner(
      @Param("ownerId") long ownerId, @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT a.*
            FROM video_assignment a
            JOIN video_assignment_class c ON c.assignment_id = a.id
           WHERE c.class_id = :classId
           ORDER BY a.id DESC
          """,
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfClass(@Param("classId") long classId);

  @Query(
      value =
          """
          SELECT a.*
            FROM video_assignment a
           WHERE a.opened_at IS NULL AND a.opens_at <= :now
           ORDER BY a.opens_at, a.id
           LIMIT :limit
             FOR UPDATE SKIP LOCKED
          """,
      nativeQuery = true)
  List<VideoAssignmentEntity> lockUnopened(@Param("now") Instant now, @Param("limit") int limit);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "UPDATE video_assignment SET opened_at = :now WHERE id = :id", nativeQuery = true)
  int markOpened(@Param("id") long id, @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT a.id AS "assignmentId", r.title AS "title", r.channel_name AS "channelName"
            FROM video_assignment a
            JOIN video_lesson_revision r
              ON r.lesson_id = a.lesson_id AND r.number = a.lesson_revision
           WHERE a.id = ANY(:ids)
          """,
      nativeQuery = true)
  List<Heading> findHeadings(@Param("ids") Long[] ids);

  @Query(
      value =
          """
          SELECT a.* FROM video_assignment a
           WHERE EXISTS (SELECT 1 FROM video_assignment_class c
                          WHERE c.assignment_id = a.id AND c.class_id = ANY(:classIds))
          """,
      nativeQuery = true)
  List<VideoAssignmentEntity> findOfClasses(@Param("classIds") Long[] classIds);

  interface Heading {
    Long getAssignmentId();

    String getTitle();

    String getChannelName();
  }
}
