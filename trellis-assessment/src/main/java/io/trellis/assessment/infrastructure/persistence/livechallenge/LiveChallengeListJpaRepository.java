package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Reads over rooms and the exam revisions they pin. */
public interface LiveChallengeListJpaRepository extends Repository<LiveChallengeEntity, Long> {
  @Query(
      value =
          """
          SELECT c.id AS "id", r.title AS "title"
            FROM live_challenge c
            JOIN question_set_revision r
              ON r.question_set_id = c.question_set_id AND r.number = c.question_set_revision
           WHERE c.id = ANY(CAST(:ids AS bigint[]))
          """,
      nativeQuery = true)
  List<Title> titlesOf(@Param("ids") Long[] ids);

  @Query(
      value =
          """
          SELECT challenge_id AS "id", CAST(count(*) AS integer) AS "players"
            FROM live_challenge_player
           WHERE challenge_id = ANY(CAST(:ids AS bigint[])) AND removed_at IS NULL
           GROUP BY challenge_id
          """,
      nativeQuery = true)
  List<Seats> playerCountsOf(@Param("ids") Long[] ids);

  // The rank counts those ahead, so equal points share a place as the room's board does.
  @Query(
      value =
          """
          SELECT me.challenge_id AS "id", me.points AS "points",
                 CASE WHEN c.phase = 'FINISHED' AND me.removed_at IS NULL THEN
                   CAST(1 + (SELECT count(*) FROM live_challenge_player o
                              WHERE o.challenge_id = me.challenge_id AND o.removed_at IS NULL
                                AND o.points > me.points) AS integer)
                 END AS "rank"
            FROM live_challenge_player me
            JOIN live_challenge c ON c.id = me.challenge_id
           WHERE me.student_id = :studentId AND me.challenge_id = ANY(CAST(:ids AS bigint[]))
          """,
      nativeQuery = true)
  List<Standing> standingsOf(@Param("studentId") Long studentId, @Param("ids") Long[] ids);

  interface Seats {
    Long getId();

    Integer getPlayers();
  }

  interface Standing {
    Long getId();

    Integer getPoints();

    Integer getRank();
  }

  interface Title {
    Long getId();

    String getTitle();
  }
}
