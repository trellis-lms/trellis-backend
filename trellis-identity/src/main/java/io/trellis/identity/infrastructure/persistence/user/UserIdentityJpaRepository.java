package io.trellis.identity.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native statements on {@code user_identity} (ADR 0004). */
public interface UserIdentityJpaRepository extends JpaRepository<UserIdentityEntity, Long> {

  @Query(
      value = "SELECT EXISTS (SELECT 1 FROM user_identity WHERE user_id = :userId)",
      nativeQuery = true)
  boolean existsByUserId(@Param("userId") Long userId);
}
