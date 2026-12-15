package io.trellis.identity.infrastructure.persistence.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native statements on {@code user_identity} (ADR 0004). */
public interface UserIdentityJpaRepository extends JpaRepository<UserIdentityEntity, Long> {

  @Query(value = "SELECT i.kind FROM user_identity i WHERE i.user_id = :userId", nativeQuery = true)
  Optional<String> findKindByUserId(@Param("userId") Long userId);
}
