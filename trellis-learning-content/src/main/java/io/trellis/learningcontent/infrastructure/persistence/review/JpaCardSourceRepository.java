package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.application.review.port.CardSourceRepository;
import io.trellis.learningcontent.domain.review.model.CardSource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements {@link CardSourceRepository}. */
@Repository
@RequiredArgsConstructor
class JpaCardSourceRepository implements CardSourceRepository {
  private final ReviewCardSourceJpaRepository sources;

  @Override
  public Optional<CardSource> addIfAbsent(final CardSource source) {
    final List<Long> ids =
        sources.insertIfAbsent(
            source.cardId(),
            source.learnerId(),
            source.sentence(),
            source.videoId().value(),
            source.transcriptId(),
            source.startMs(),
            source.endMs(),
            source.createdAt());
    if (ids.isEmpty()) {
      return Optional.empty();
    }
    return sources
        .findOwned(ids.getFirst(), source.cardId(), source.learnerId())
        .map(ReviewEntities::toDomain);
  }

  @Override
  public Optional<CardSource> findOwned(
      final long sourceId, final long cardId, final long learnerId) {
    return sources.findOwned(sourceId, cardId, learnerId).map(ReviewEntities::toDomain);
  }

  @Override
  public Optional<CardSource> findBySentence(
      final long cardId, final String videoId, final long startMs) {
    return sources.findSame(cardId, videoId, startMs).map(ReviewEntities::toDomain);
  }

  @Override
  public void delete(final long sourceId) {
    sources.deleteById(sourceId);
  }

  @Override
  public int countOfCard(final long cardId) {
    return sources.countOfCard(cardId);
  }

  @Override
  public List<CardSource> ofCards(final Collection<Long> cardIds, final long learnerId) {
    if (cardIds.isEmpty()) {
      return List.of();
    }
    return sources.ofCards(cardIds, learnerId).stream().map(ReviewEntities::toDomain).toList();
  }
}
