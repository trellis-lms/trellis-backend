package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTeachingClassRepository implements TeachingClassRepository {
  private final TeachingClassJpaRepository classes;

  @Override
  public Optional<TeachingClass> findById(final Long id) {
    return classes.findById(id).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public boolean existsById(final Long id) {
    return classes.existsById(id);
  }

  @Override
  public Optional<TeachingClass> lockForShare(final Long id) {
    return classes.lockForShare(id).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public Optional<TeachingClass> lockForUpdate(final Long id) {
    return classes.lockForUpdate(id).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public TeachingClass create(
      final Long ownerId, final String name, final String description, final Instant now) {
    final TeachingClassEntity entity = new TeachingClassEntity();
    entity.setOwnerId(ownerId);
    entity.setName(name);
    entity.setDescription(description);
    entity.setVersion(TeachingClass.FIRST_VERSION);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return TeachingClassEntityMapper.toDomain(classes.save(entity));
  }

  @Override
  public void update(final TeachingClass next) {
    final int rows =
        classes.updateIfVersionMatches(
            next.id(),
            next.name(),
            next.description(),
            next.archivedAt(),
            next.version(),
            next.updatedAt());
    JdbcSupport.requireUpdated(rows, TeachingClass.AGGREGATE_TYPE, next.id());
  }
}
