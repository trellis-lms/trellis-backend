package io.trellis.assessment.infrastructure.persistence.gradebook;

import io.trellis.assessment.api.dto.GradebookStatus;
import io.trellis.assessment.api.dto.HandInStatus;
import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.application.gradebook.port.GradebookCandidates;
import io.trellis.assessment.application.gradebook.port.GradebookFilter;
import io.trellis.assessment.application.gradebook.port.GradebookHomeFigures;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.port.GradebookRow;
import io.trellis.assessment.application.gradebook.port.GradebookScope;
import io.trellis.assessment.application.gradebook.view.GradebookFiguresView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * One statement for a page and one for the figures, over {@link GradebookStatement}. The cursor
 * holds no name: it names the last row's round and seat, and the name is looked up again.
 */
@Repository
@RequiredArgsConstructor
class JpaGradebookQueries implements GradebookQueries {
  private static final int CURSOR_KEYS = 3;
  private static final KeysetQuery KEYSET =
      KeysetQuery.ascending(
          SortKey.of("given_key", KeyType.LONG),
          SortKey.of("round_id", KeyType.LONG),
          SortKey.of("sort_name", KeyType.STRING),
          SortKey.of("seat_key", KeyType.LONG));
  private static final String PAGE = "SELECT g.* FROM (%s) g WHERE TRUE";
  private static final String FIGURES =
      """
      SELECT count(*) AS total,
             count(*) FILTER (WHERE g.hand_in_status <> 'NOT_HANDED_IN') AS handed_in,
             count(*) FILTER (WHERE g.marking_status = 'TO_MARK') AS waiting,
             round(avg(g.score_ten), 2) AS average,
             max(g.score_ten) AS highest,
             min(g.score_ten) AS lowest
        FROM (%s) g
       WHERE TRUE
      """;
  private static final String HOME =
      """
      SELECT GROUPING(g.round_id) AS by_class, g.round_id, g.class_id,
             count(*) FILTER (WHERE g.hand_in_status <> 'NOT_HANDED_IN') AS submitted,
             count(*) FILTER (WHERE g.marking_status = 'TO_MARK') AS to_mark,
             count(*) FILTER (WHERE g.marking_status IN ('READY', 'CHANGED')) AS ready,
             avg(g.score / NULLIF(g.max_score, 0)) AS share
        FROM (%s) g
       GROUP BY GROUPING SETS ((g.round_id), (g.class_id))
      """;
  private static final String HANDED_IN = "g.hand_in_status <> 'NOT_HANDED_IN'";
  private static final String HAND_IN_IS = "g.hand_in_status = :status";
  private static final String MARKING_IS = "g.marking_status = :status";
  private static final String AT_LEAST = "g.score_ten >= :minScore";
  private static final String AT_MOST = "g.score_ten <= :maxScore";
  private static final String FROM = "g.handed_in_at >= :handedInFrom";
  private static final String TO = "g.handed_in_at < :handedInTo";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;
  private final GradebookJpaRepository candidates;

  @Override
  public GradebookCandidates candidatesOf(final Long ownerId) {
    final Set<Long> classIds = new HashSet<>();
    final Set<Taker> seats = new HashSet<>();
    for (final GradebookJpaRepository.CandidateRow row : candidates.candidatesOf(ownerId)) {
      switch (row.getSource()) {
        case GradebookJpaRepository.CLASS_SOURCE -> classIds.add(row.getId());
        case GradebookJpaRepository.GUEST_SOURCE -> seats.add(Taker.guest(row.getId()));
        default -> seats.add(Taker.student(row.getId()));
      }
    }
    return new GradebookCandidates(classIds, seats);
  }

  @Override
  public CursorPage<GradebookRow> page(
      final GradebookScope scope,
      final GradebookFilter filter,
      final String after,
      final int limit,
      final Instant now) {
    final Cursor cursor = after == null ? null : positionOf(cursors.decode(after), scope);
    final FilteredSelect select = select(PAGE, scope, filter, now).seek(KEYSET, cursor, limit);

    final List<Tuple> found = run(select);
    final CursorPage<Tuple> page =
        CursorPage.fromLookahead(
            found,
            limit,
            row ->
                new Cursor(
                    List.of(
                        row.get("given_key").toString(),
                        row.get("round_id").toString(),
                        row.get("seat_key").toString())),
            cursors);
    return page.map(JpaGradebookQueries::toRow);
  }

  @Override
  public GradebookFiguresView figures(
      final GradebookScope scope, final GradebookFilter filter, final Instant now) {
    final Tuple figures = run(select(FIGURES, scope, filter, now)).getFirst();
    return new GradebookFiguresView(
        figures.get("total", Number.class).longValue(),
        figures.get("handed_in", Number.class).longValue(),
        figures.get("waiting", Number.class).longValue(),
        figures.get("average", BigDecimal.class),
        figures.get("highest", BigDecimal.class),
        figures.get("lowest", BigDecimal.class));
  }

  @Override
  public GradebookHomeFigures homeFigures(final GradebookScope scope, final Instant now) {
    final Map<Long, GradebookHomeFigures.Round> rounds = new HashMap<>();
    final Map<Long, Long> toMarkByClass = new HashMap<>();
    final GradebookFilter everything =
        new GradebookFilter(null, null, null, null, null, null, null);
    for (final Tuple row : run(select(HOME, scope, everything, now))) {
      final int toMark = row.get("to_mark", Number.class).intValue();
      if (row.get("by_class", Number.class).intValue() == 1) {
        final Long classId = idOf(row, "class_id");
        if (classId != null && toMark > 0) {
          toMarkByClass.put(classId, (long) toMark);
        }
      } else {
        final BigDecimal share = row.get("share", BigDecimal.class);
        rounds.put(
            idOf(row, "round_id"),
            new GradebookHomeFigures.Round(
                row.get("submitted", Number.class).intValue(),
                toMark,
                row.get("ready", Number.class).intValue(),
                share == null ? null : share.doubleValue()));
      }
    }
    return new GradebookHomeFigures(rounds, toMarkByClass);
  }

  private List<Tuple> run(final FilteredSelect select) {
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);
    final List<Tuple> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((Tuple) row);
    }
    return rows;
  }

  private static FilteredSelect select(
      final String outer,
      final GradebookScope scope,
      final GradebookFilter filter,
      final Instant now) {
    final List<Map.Entry<Taker, String>> names = List.copyOf(scope.sortNames().entrySet());
    final List<GradebookScope.Membership> members = scope.memberships();
    final FilteredSelect select =
        FilteredSelect.from(
                outer.formatted(
                    GradebookStatement.rows(
                        filter.roundId() != null,
                        filter.classId() != null,
                        scope.matched() != null)))
            .bind("ownerId", scope.ownerId())
            .bind("now", now)
            .bind("overdueBefore", now.minus(ExamAttempt.GRACE))
            .bind(
                "memberClassIds",
                members.stream().map(GradebookScope.Membership::classId).toArray(Long[]::new))
            .bind(
                "memberStudentIds",
                members.stream().map(GradebookScope.Membership::studentId).toArray(Long[]::new))
            .bind(
                "memberClassRanks",
                members.stream().map(GradebookScope.Membership::classRank).toArray(Long[]::new))
            .bind(
                "seatKeys",
                names.stream().map(entry -> entry.getKey().seatKey()).toArray(Long[]::new))
            .bind("sortNames", names.stream().map(Map.Entry::getValue).toArray(String[]::new));
    if (filter.roundId() != null) {
      select.bind("roundId", filter.roundId());
    }
    if (filter.classId() != null) {
      select.bind("classId", filter.classId());
    }
    if (scope.matched() != null) {
      select.bind("matched", scope.matched().stream().map(Taker::seatKey).toArray(Long[]::new));
    }
    applyStatus(select, filter.status());
    select
        .andIfPresent(AT_LEAST, "minScore", filter.minScore(), score -> score)
        .andIfPresent(AT_MOST, "maxScore", filter.maxScore(), score -> score)
        .andIfPresent(FROM, "handedInFrom", filter.handedInFrom(), time -> time)
        .andIfPresent(TO, "handedInTo", filter.handedInTo(), time -> time);
    return select;
  }

  private static void applyStatus(final FilteredSelect select, final GradebookStatus status) {
    if (status == null) {
      return;
    }
    switch (status) {
      case HANDED_IN -> select.and(HANDED_IN);
      case LATE, NOT_HANDED_IN -> select.and(HAND_IN_IS).bind("status", status.name());
      case TO_MARK, READY, RELEASED, CHANGED ->
          select.and(MARKING_IS).bind("status", status.name());
    }
  }

  /** The stored cursor with the last row's name put back between the round and the seat. */
  private static Cursor positionOf(final Cursor cursor, final GradebookScope scope) {
    if (cursor.keys().size() != CURSOR_KEYS) {
      throw invalidCursor();
    }
    final String seatKey = cursor.key(2);
    final String sortName = scope.sortNames().get(takerOf(seatKey));
    if (sortName == null) {
      throw invalidCursor();
    }
    return new Cursor(List.of(cursor.key(0), cursor.key(1), sortName, seatKey));
  }

  private static Taker takerOf(final String seatKey) {
    try {
      return Taker.ofSeatKey(Long.parseLong(seatKey));
    } catch (NumberFormatException notANumber) {
      throw invalidCursor();
    }
  }

  private static TrellisException invalidCursor() {
    return new TrellisException(
        PlatformErrorCode.INVALID_CURSOR, CommonMessages.CURSOR_INVALID_OR_EXPIRED);
  }

  private static GradebookRow toRow(final Tuple row) {
    final String marking = row.get("marking_status", String.class);
    return new GradebookRow(
        new Taker(idOf(row, "student_id"), idOf(row, "guest_id")),
        RoundSeatEntry.valueOf(row.get("entry", String.class)),
        idOf(row, "class_id"),
        idOf(row, "round_id"),
        row.get("round_name", String.class),
        instantOf(row, "given_at"),
        instantOf(row, "due_at"),
        HandInStatus.valueOf(row.get("hand_in_status", String.class)),
        instantOf(row, "handed_in_at"),
        marking == null ? null : PaperStatus.valueOf(marking),
        row.get("score", BigDecimal.class),
        row.get("max_score", BigDecimal.class),
        row.get("score_ten", BigDecimal.class),
        idOf(row, "attempt_id"));
  }

  private static Long idOf(final Tuple row, final String column) {
    final Number value = row.get(column, Number.class);
    return value == null ? null : value.longValue();
  }

  private static Instant instantOf(final Tuple row, final String column) {
    final Object value = row.get(column);
    return switch (value) {
      case null -> null;
      case Instant instant -> instant;
      case OffsetDateTime offset -> offset.toInstant();
      case java.sql.Timestamp timestamp -> timestamp.toInstant();
      default -> throw new IllegalStateException(CommonMessages.IS_REQUIRED.formatted(column));
    };
  }
}
