package io.trellis.assessment.application.mistake.port;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSort;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeSnapshot;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The reads of the notebook. Every one takes the learner and the moment: an answer of an exam paper
 * counts only once the paper's key is open to the learner at that moment.
 */
public interface MistakeQueries {
  List<EntryRow> page(Scope scope, Filter filter, MistakeSort sort, long offset, int limit);

  /** How many entries pass the filter, by state; the filter's own state is left out. */
  StateCounts count(Scope scope, Filter filter);

  /** Empty for an item of another learner, or with nothing the learner may see. */
  Optional<EntryRow> entry(Scope scope, Long itemId);

  /** Still wrong entries, the most missed first. */
  List<EntryRow> practice(Scope scope, Filter filter, int limit);

  /** The visible answers of the items, oldest first. */
  List<EventRow> eventsOf(Scope scope, List<Long> itemIds);

  List<SourceCount> countsBySource(Scope scope);

  List<KindCount> missesByKind(Scope scope);

  List<EntryRow> recentlyFixed(Scope scope, int limit);

  /** Visible misses of a kind that cannot be asked again. */
  long resultOnly(Scope scope);

  /** Exams handed in whose key is not wholly open to the learner. */
  long hiddenExams(Scope scope);

  List<OriginRow> origins(Scope scope, Filter filter, long offset, int limit);

  long countOrigins(Scope scope, Filter filter);

  /** The titles of the learner's own sets among the ids. */
  List<SetName> setNames(Long learnerId, List<Long> setIds);

  record SetName(Long id, String title, String subject) {}

  record Scope(Long learnerId, Instant now) {}

  /**
   * Every part is null when it does not narrow.
   *
   * @param originType with {@code originId}, one place mistakes were made in
   */
  record Filter(
      MistakeSource source,
      MistakeSource originType,
      String originId,
      MistakeState state,
      String search) {
    public static final Filter NONE = new Filter(null, null, null, null, null);
  }

  record EntryRow(
      Long itemId,
      MistakeSource source,
      MistakeKind kind,
      int misses,
      Instant lastMissedAt,
      Instant fixedAt,
      Long questionRevisionId,
      Long setId,
      String questionId,
      MistakeSnapshot snapshot) {}

  record EventRow(
      Long itemId,
      boolean correct,
      Instant occurredAt,
      MistakeAnswer answer,
      MistakeSource contextType,
      String contextId,
      String contextTitle,
      Long attemptId,
      Instant responsesFrom,
      Instant explanationsFrom) {}

  record OriginRow(MistakeSource type, String id, String title, Instant at) {}

  record StateCounts(long open, long fixed) {}

  record SourceCount(MistakeSource source, long open, long fixed) {}

  record KindCount(MistakeKind kind, long misses) {}
}
