package io.trellis.assessment.infrastructure.persistence.mistake;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSort;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeSnapshot;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
class JpaMistakeQueries implements MistakeQueries {
  private static final String BY_FIXED_AT = "FIXED_AT";

  private final MistakeItemJpaRepository items;
  private final MistakeEventJpaRepository events;
  private final MistakePaperJpaRepository papers;
  private final JsonMapper json;

  @Override
  public List<EntryRow> page(
      final Scope scope,
      final Filter filter,
      final MistakeSort sort,
      final long offset,
      final int limit) {
    return entries(scope, filter, null, sort.name(), offset, limit);
  }

  @Override
  public StateCounts count(final Scope scope, final Filter filter) {
    long open = 0;
    long fixed = 0;
    for (final MistakeItemJpaRepository.CountRow row : counts(scope, filter)) {
      open += row.getOpen();
      fixed += row.getFixed();
    }
    return new StateCounts(open, fixed);
  }

  @Override
  public Optional<EntryRow> entry(final Scope scope, final Long itemId) {
    return entries(scope, Filter.NONE, itemId, MistakeSort.RECENT.name(), 0, 1).stream()
        .findFirst();
  }

  @Override
  public List<EntryRow> practice(final Scope scope, final Filter filter, final int limit) {
    final Filter open =
        new Filter(
            filter.source(),
            filter.originType(),
            filter.originId(),
            MistakeState.OPEN,
            filter.search());
    return entries(scope, open, null, MistakeSort.MOST_MISSED.name(), 0, limit);
  }

  @Override
  public List<EntryRow> recentlyFixed(final Scope scope, final int limit) {
    final Filter fixed = new Filter(null, null, null, MistakeState.FIXED, null);
    return entries(scope, fixed, null, BY_FIXED_AT, 0, limit);
  }

  @Override
  public List<EventRow> eventsOf(final Scope scope, final List<Long> itemIds) {
    return events.seenOf(scope.learnerId(), scope.now(), itemIds.toArray(Long[]::new)).stream()
        .map(
            row ->
                new EventRow(
                    row.getItemId(),
                    row.getCorrect(),
                    row.getOccurredAt(),
                    row.getAnswer() == null
                        ? null
                        : json.readValue(row.getAnswer(), MistakeAnswer.class),
                    sourceOf(row.getContextType()),
                    row.getContextId(),
                    row.getContextTitle(),
                    row.getAttemptId(),
                    row.getResponsesFrom(),
                    row.getExplanationsFrom()))
        .toList();
  }

  @Override
  public List<SourceCount> countsBySource(final Scope scope) {
    return counts(scope, Filter.NONE).stream()
        .map(row -> new SourceCount(sourceOf(row.getSource()), row.getOpen(), row.getFixed()))
        .toList();
  }

  @Override
  public List<KindCount> missesByKind(final Scope scope) {
    return items.kinds(scope.learnerId(), scope.now()).stream()
        .map(row -> new KindCount(MistakeKind.valueOf(row.getKind()), row.getMisses()))
        .filter(count -> count.kind().askable())
        .toList();
  }

  @Override
  public long resultOnly(final Scope scope) {
    return items.resultOnly(scope.learnerId(), scope.now());
  }

  @Override
  public long hiddenExams(final Scope scope) {
    return papers.hiddenExams(scope.learnerId(), scope.now());
  }

  @Override
  public List<OriginRow> origins(
      final Scope scope, final Filter filter, final long offset, final int limit) {
    return events
        .origins(
            scope.learnerId(),
            scope.now(),
            nameOf(filter.source()),
            nameOf(filter.originType()),
            filter.originId(),
            patternOf(filter.search()),
            offset,
            limit)
        .stream()
        .map(
            row -> new OriginRow(sourceOf(row.getType()), row.getId(), row.getTitle(), row.getAt()))
        .toList();
  }

  @Override
  public long countOrigins(final Scope scope, final Filter filter) {
    return events.countOrigins(
        scope.learnerId(),
        scope.now(),
        nameOf(filter.source()),
        nameOf(filter.originType()),
        filter.originId(),
        patternOf(filter.search()));
  }

  @Override
  public List<SetName> setNames(final Long learnerId, final List<Long> setIds) {
    if (setIds.isEmpty()) {
      return List.of();
    }
    return items.setNames(learnerId, setIds.toArray(Long[]::new)).stream()
        .map(row -> new SetName(row.getId(), row.getTitle(), row.getSubject()))
        .toList();
  }

  private List<EntryRow> entries(
      final Scope scope,
      final Filter filter,
      final Long itemId,
      final String sort,
      final long offset,
      final int limit) {
    return items
        .page(
            scope.learnerId(),
            scope.now(),
            nameOf(filter.source()),
            nameOf(filter.originType()),
            filter.originId(),
            patternOf(filter.search()),
            filter.state() == null ? null : filter.state().name(),
            itemId,
            sort,
            offset,
            limit)
        .stream()
        .map(
            row ->
                new EntryRow(
                    row.getItemId(),
                    sourceOf(row.getSource()),
                    MistakeKind.valueOf(row.getKind()),
                    row.getMisses(),
                    row.getLastMissedAt(),
                    row.getFixedAt(),
                    row.getQuestionRevisionId(),
                    row.getSetId(),
                    row.getQuestionId(),
                    row.getSnapshot() == null
                        ? null
                        : json.readValue(row.getSnapshot(), MistakeSnapshot.class)))
        .toList();
  }

  private List<MistakeItemJpaRepository.CountRow> counts(final Scope scope, final Filter filter) {
    return items.counts(
        scope.learnerId(),
        scope.now(),
        nameOf(filter.source()),
        nameOf(filter.originType()),
        filter.originId(),
        patternOf(filter.search()));
  }

  private static String nameOf(final MistakeSource source) {
    return source == null ? null : source.name();
  }

  private static MistakeSource sourceOf(final String name) {
    return name == null ? null : MistakeSource.valueOf(name);
  }

  private static String patternOf(final String search) {
    return search == null
        ? null
        : "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }
}
