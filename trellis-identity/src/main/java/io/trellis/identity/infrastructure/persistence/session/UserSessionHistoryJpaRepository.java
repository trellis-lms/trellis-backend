package io.trellis.identity.infrastructure.persistence.session;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Inserts into {@code user_session_history}. Ending a session updates the history in the same
 * statement as the live row ({@link UserSessionJpaRepository}).
 */
public interface UserSessionHistoryJpaRepository
    extends JpaRepository<UserSessionHistoryEntity, Long> {}
