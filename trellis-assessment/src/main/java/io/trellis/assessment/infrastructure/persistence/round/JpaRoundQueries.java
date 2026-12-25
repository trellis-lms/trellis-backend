package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.round.port.RoundFilter;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaRoundQueries implements RoundQueries {
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT r.* FROM exam_round r WHERE TRUE";
  private static final String OWNED_BY = "r.owner_id = :ownerId";

  /** The state the round is in at :now, the SQL form of {@link ExamRound#stateAt}. */
  private static final String IN_STATE =
      """
      (CASE WHEN r.state IN ('SCHEDULED', 'OPEN') AND r.closes_at <= :now THEN 'CLOSED'
            WHEN r.state = 'SCHEDULED' AND (r.opens_at IS NULL OR r.opens_at <= :now) THEN 'OPEN'
            ELSE r.state END) = :state
      """;

  private static final String FOR_CLASS =
      "EXISTS (SELECT 1 FROM exam_round_class c WHERE c.round_id = r.id AND c.class_id = :classId)";
  private static final String FOR_EXAM = "r.question_set_id = :questionSetId";
  private static final String NAME_CONTAINS = "r.name ILIKE :name";

  private static final String LIVE_IDS =
      """
      SELECT r.id FROM exam_round r
       WHERE r.owner_id = :ownerId AND r.state IN ('SCHEDULED', 'OPEN')
         AND (r.closes_at IS NULL OR r.closes_at > :now)
      """;

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;
  private final ExamRoundJpaRepository rounds;
  private final RoundRows rows;

  @Override
  public CursorPage<ExamRound> pageOwnedBy(
      final Long ownerId,
      final RoundFilter filter,
      final String after,
      final int limit,
      final Instant now) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT)
            .and(OWNED_BY)
            .bind("ownerId", ownerId)
            .andIfPresent(FOR_CLASS, "classId", filter.classId(), id -> id)
            .andIfPresent(FOR_EXAM, "questionSetId", filter.questionSetId(), id -> id)
            .andIfPresent(
                NAME_CONTAINS,
                "name",
                filter.query() == null ? null : JdbcSupport.containsPattern(filter.query()));
    final RoundState state = filter.state();
    if (state != null) {
      select.and(IN_STATE).bind("state", state.name()).bind("now", now);
    }
    select.seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), ExamRoundEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<ExamRoundEntity> found = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      found.add((ExamRoundEntity) row);
    }
    final CursorPage<ExamRoundEntity> page =
        KEYSET.page(found, limit, row -> List.of(row.getId()), cursors);
    final Map<Long, ExamRound> byId =
        rows.toRounds(page.items()).stream()
            .collect(Collectors.toMap(ExamRound::id, round -> round));
    return page.map(row -> byId.get(row.getId()));
  }

  @Override
  public List<Long> liveIdsOwnedBy(final Long ownerId, final Instant now) {
    final Query query = entityManager.createNativeQuery(LIVE_IDS, Long.class);
    query.setParameter("ownerId", ownerId).setParameter("now", now);
    final List<Long> ids = new ArrayList<>();
    for (final Object id : query.getResultList()) {
      ids.add((Long) id);
    }
    return ids;
  }

  @Override
  public Map<Long, RoundExamView> examsOf(final Collection<Long> roundIds) {
    if (roundIds.isEmpty()) {
      return Map.of();
    }
    return rounds.examsOf(roundIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                ExamRoundJpaRepository.ExamRow::getRoundId,
                row ->
                    new RoundExamView(
                        row.getQuestionSetId().toString(),
                        row.getRevision(),
                        row.getTitle(),
                        row.getQuestionCount(),
                        row.getTotalPoints())));
  }
}
