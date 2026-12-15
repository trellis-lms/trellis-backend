package io.trellis.identity.infrastructure.persistence.user;

import org.springframework.data.jpa.repository.JpaRepository;

/** Inserts into {@code user_admin_action}; the history is never read back by a statement here. */
public interface UserAdminActionJpaRepository extends JpaRepository<UserAdminActionEntity, Long> {}
