package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code live_challenge_ticket} (ADR 0004). */
public interface LiveChallengeTicketJpaRepository
    extends JpaRepository<LiveChallengeTicketEntity, Long> {
  /** One statement consumes the ticket, so two handshakes cannot both use it. */
  @Query(
      value =
          """
          DELETE FROM live_challenge_ticket
           WHERE token_hash = :tokenHash AND challenge_id = :challengeId AND expires_at > :now
          RETURNING *
          """,
      nativeQuery = true)
  Optional<LiveChallengeTicketEntity> consume(
      @Param("tokenHash") String tokenHash,
      @Param("challengeId") Long challengeId,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM live_challenge_ticket WHERE expires_at <= :now", nativeQuery = true)
  int purge(@Param("now") Instant now);
}
