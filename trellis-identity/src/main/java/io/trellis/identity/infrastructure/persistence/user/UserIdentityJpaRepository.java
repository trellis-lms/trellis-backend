package io.trellis.identity.infrastructure.persistence.user;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native statements on {@code user_identity} (ADR 0004). */
public interface UserIdentityJpaRepository extends JpaRepository<UserIdentityEntity, Long> {

  @Query(
      value = "SELECT i.kind FROM user_identity i WHERE i.user_id = :userId LIMIT 1",
      nativeQuery = true)
  Optional<String> findKindByUserId(@Param("userId") Long userId);

  @Query(
      value =
          """
          SELECT EXISTS (
            SELECT 1
              FROM user_identity i
             WHERE i.user_id = :userId
               AND i.issuer = :issuer
               AND i.created_at >= :since)
          """,
      nativeQuery = true)
  boolean existsSince(
      @Param("userId") Long userId, @Param("issuer") String issuer, @Param("since") Instant since);

  @Query(
      value =
          """
          SELECT i.email
            FROM user_identity i
           WHERE i.user_id = :userId AND i.email IS NOT NULL
           ORDER BY i.id
          """,
      nativeQuery = true)
  List<String> findEmailsByUserId(@Param("userId") Long userId);
}
