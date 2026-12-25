package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.application.classpost.port.ClassPostRepository;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaClassPostRepository implements ClassPostRepository {
  private final ClassPostJpaRepository posts;

  @Override
  public Optional<ClassPost> findById(final Long id) {
    return posts.findById(id).map(ClassPostEntityMapper::toDomain);
  }

  @Override
  public Optional<Long> classIdOf(final Long id) {
    return posts.classIdOf(id);
  }

  @Override
  public Optional<ClassPost> lockForUpdate(final Long id) {
    return posts.lockForUpdate(id).map(ClassPostEntityMapper::toDomain);
  }

  @Override
  public ClassPost create(
      final Long classId,
      final Long authorId,
      final String title,
      final String body,
      final ClassPostState state,
      final Instant now) {
    final ClassPostEntity entity = new ClassPostEntity();
    entity.setClassId(classId);
    entity.setAuthorId(authorId);
    entity.setTitle(title);
    entity.setBody(body);
    entity.setState(state);
    entity.setPublishedAt(state == ClassPostState.PUBLISHED ? now : null);
    entity.setVersion(ClassPost.FIRST_VERSION);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return ClassPostEntityMapper.toDomain(posts.save(entity));
  }

  @Override
  public void update(final ClassPost next) {
    final int rows =
        posts.updateIfVersionMatches(
            next.id(),
            next.title(),
            next.body(),
            next.state().name(),
            next.pinnedAt(),
            next.publishedAt(),
            next.editedAt(),
            next.version(),
            next.updatedAt());
    JdbcSupport.requireUpdated(rows, ClassPost.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void delete(final ClassPost post) {
    final int rows = posts.deleteIfVersionMatches(post.id(), post.version());
    JdbcSupport.requireUpdated(rows, ClassPost.AGGREGATE_TYPE, post.id());
  }

  @Override
  public long countPinned(final Long classId) {
    return posts.countPinned(classId);
  }
}
