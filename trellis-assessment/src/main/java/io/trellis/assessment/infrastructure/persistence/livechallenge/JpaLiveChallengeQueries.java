package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.dto.LiveChallengeState;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeFilter;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.livechallenge.view.MyLiveStandingView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaLiveChallengeQueries implements LiveChallengeQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          KeysetQuery.SortKey.of("c.created_at", KeyType.TIMESTAMP),
          KeysetQuery.SortKey.of("c.id", KeyType.LONG));

  private static final String SELECT = "SELECT c.* FROM live_challenge c WHERE TRUE";

  private static final String MINE =
      """
      ((c.phase NOT IN ('FINISHED', 'CANCELLED')
          AND c.class_id = ANY(CAST(:classIds AS bigint[]))
          AND NOT EXISTS (SELECT 1 FROM live_challenge_player x
                           WHERE x.challenge_id = c.id AND x.student_id = :studentId
                             AND x.removed_at IS NOT NULL))
        OR (c.phase = 'FINISHED'
          AND EXISTS (SELECT 1 FROM live_challenge_player p
                       WHERE p.challenge_id = c.id AND p.student_id = :studentId)))
      """;

  private final EntityManager entityManager;
  private final CursorCodec cursorCodec;
  private final LiveChallengeEntityMapper mapper;
  private final LiveChallengeListJpaRepository reads;
  private final LiveChallengeQuestionJpaRepository questions;

  @Override
  public CursorPage<LiveChallenge> ownedBy(final LiveChallengeFilter filter) {
    return page(
        FilteredSelect.from(SELECT).and("c.owner_id = :ownerId").bind("ownerId", filter.ownerId()),
        filter);
  }

  @Override
  public CursorPage<LiveChallenge> of(
      final Long studentId, final Collection<Long> classIds, final LiveChallengeFilter filter) {
    return page(
        FilteredSelect.from(SELECT)
            .and(MINE)
            .bind("studentId", studentId)
            .bind("classIds", classIds.toArray(Long[]::new)),
        filter);
  }

  @Override
  public Map<Long, String> examTitlesOf(final Collection<Long> challengeIds) {
    if (challengeIds.isEmpty()) {
      return Map.of();
    }
    return reads.titlesOf(challengeIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                LiveChallengeListJpaRepository.Title::getId,
                LiveChallengeListJpaRepository.Title::getTitle));
  }

  @Override
  public Map<Long, Integer> playerCountsOf(final Collection<Long> challengeIds) {
    if (challengeIds.isEmpty()) {
      return Map.of();
    }
    return reads.playerCountsOf(challengeIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                LiveChallengeListJpaRepository.Seats::getId,
                LiveChallengeListJpaRepository.Seats::getPlayers));
  }

  @Override
  public Map<Long, MyLiveStandingView> standingsOf(
      final Long studentId, final Collection<Long> challengeIds) {
    if (challengeIds.isEmpty()) {
      return Map.of();
    }
    return reads.standingsOf(studentId, challengeIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                LiveChallengeListJpaRepository.Standing::getId,
                row -> new MyLiveStandingView(row.getRank(), row.getPoints())));
  }

  @Override
  public boolean playerMaySee(
      final Long studentId,
      final List<Long> prompts,
      final List<Long> choices,
      final List<Long> explanations) {
    return questions.playerMaySee(
        studentId,
        prompts.toArray(Long[]::new),
        choices.toArray(Long[]::new),
        explanations.toArray(Long[]::new));
  }

  private CursorPage<LiveChallenge> page(
      final FilteredSelect select, final LiveChallengeFilter filter) {
    final Cursor cursor = filter.after() == null ? null : cursorCodec.decode(filter.after());
    select.andIfPresent("c.class_id = :classId", "classId", filter.classId(), id -> id);
    if (filter.state() != null) {
      select.and(
          filter.state() == LiveChallengeState.OPEN
              ? "c.phase NOT IN ('FINISHED', 'CANCELLED')"
              : "c.phase = :phase");
      if (filter.state() != LiveChallengeState.OPEN) {
        select.bind("phase", filter.state().name());
      }
    }
    select.seek(KEYSET, cursor, filter.first());

    final Query query = entityManager.createNativeQuery(select.sql(), LiveChallengeEntity.class);
    select.parameters().forEach(query::setParameter);
    @SuppressWarnings("unchecked") // A native query bound to an entity yields only that entity.
    final List<LiveChallengeEntity> rows = query.getResultList();

    return KEYSET
        .page(rows, filter.first(), row -> List.of(row.getCreatedAt(), row.getId()), cursorCodec)
        .map(mapper::toDomain);
  }
}
