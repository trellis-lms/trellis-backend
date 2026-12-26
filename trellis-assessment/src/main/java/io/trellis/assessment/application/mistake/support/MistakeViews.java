package io.trellis.assessment.application.mistake.support;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.view.MistakeAnswerView;
import io.trellis.assessment.application.mistake.view.MistakeOptionView;
import io.trellis.assessment.application.mistake.view.MistakeOriginView;
import io.trellis.assessment.application.mistake.view.MistakeQuestionView;
import io.trellis.assessment.application.mistake.view.MistakeSentenceView;
import io.trellis.assessment.application.mistake.view.MistakeView;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeSnapshot;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassPlace;
import io.trellis.classroom.api.ClassRoster;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Lays out entries for their learner: where each was missed, what was answered and the question
 * itself. A fixed number of queries, however many entries.
 */
@Component
@RequiredArgsConstructor
public class MistakeViews {
  private static final String TRUE_OPTION = "true";
  private static final String FALSE_OPTION = "false";

  private final MistakeQueries queries;
  private final QuestionRepository questionRepository;
  private final RoundRepository roundRepository;
  private final ClassRoster classRoster;

  public List<MistakeView> of(
      final MistakeQueries.Scope scope, final List<MistakeQueries.EntryRow> entries) {
    if (entries.isEmpty()) {
      return List.of();
    }
    final Map<Long, List<MistakeQueries.EventRow>> events =
        queries
            .eventsOf(scope, entries.stream().map(MistakeQueries.EntryRow::itemId).toList())
            .stream()
            .collect(Collectors.groupingBy(MistakeQueries.EventRow::itemId));
    final Map<Long, QuestionRevision> revisions =
        questionRepository.findRevisionsByIds(
            entries.stream()
                .map(MistakeQueries.EntryRow::questionRevisionId)
                .filter(Objects::nonNull)
                .toList());
    final Places places =
        placesOf(
            scope,
            events.values().stream()
                .flatMap(List::stream)
                .filter(event -> !event.correct() && event.contextType() != null)
                .map(event -> new Place(event.contextType(), event.contextId()))
                .distinct()
                .toList());
    return entries.stream()
        .map(
            entry ->
                viewOf(
                    scope,
                    entry,
                    events.getOrDefault(entry.itemId(), List.of()),
                    revisions.get(entry.questionRevisionId()),
                    places))
        .toList();
  }

  /** The places named, in the order given. */
  public List<MistakeOriginView> originsOf(
      final MistakeQueries.Scope scope, final List<MistakeQueries.OriginRow> rows) {
    final Places places =
        placesOf(scope, rows.stream().map(row -> new Place(row.type(), row.id())).toList());
    return rows.stream()
        .map(row -> originOf(places, new Place(row.type(), row.id()), row.title(), row.at(), null))
        .toList();
  }

  private MistakeView viewOf(
      final MistakeQueries.Scope scope,
      final MistakeQueries.EntryRow entry,
      final List<MistakeQueries.EventRow> events,
      final QuestionRevision revision,
      final Places places) {
    final List<MistakeQueries.EventRow> misses =
        events.stream().filter(event -> !event.correct()).toList();
    final Map<Place, MistakeQueries.EventRow> latest = new LinkedHashMap<>();
    for (int index = misses.size() - 1; index >= 0; index--) {
      final MistakeQueries.EventRow miss = misses.get(index);
      if (miss.contextType() != null) {
        latest.putIfAbsent(new Place(miss.contextType(), miss.contextId()), miss);
      }
    }
    final List<MistakeOriginView> origins =
        latest.entrySet().stream()
            .map(
                place ->
                    originOf(
                        places,
                        place.getKey(),
                        place.getValue().contextTitle(),
                        place.getValue().occurredAt(),
                        place.getValue().attemptId()))
            .toList();
    return new MistakeView(
        entry.itemId().toString(),
        entry.source(),
        entry.kind(),
        entry.fixedAt() == null ? MistakeState.OPEN : MistakeState.FIXED,
        entry.misses(),
        entry.lastMissedAt(),
        entry.fixedAt(),
        origins,
        misses.isEmpty() ? null : answerOf(scope.now(), misses.getLast()),
        questionOf(scope.now(), entry, events, revision),
        sentenceOf(entry.snapshot()),
        entry.setId() == null ? null : entry.setId().toString(),
        entry.questionId());
  }

  /** What was typed on a paper follows the paper's own rule for showing answers given. */
  private static MistakeAnswerView answerOf(final Instant now, final MistakeQueries.EventRow miss) {
    final boolean shut =
        miss.attemptId() != null
            && (miss.responsesFrom() == null || miss.responsesFrom().isAfter(now));
    final MistakeAnswer answer = miss.answer();
    return shut || answer == null ? null : new MistakeAnswerView(answer.optionIds(), answer.text());
  }

  private static MistakeQuestionView questionOf(
      final Instant now,
      final MistakeQueries.EntryRow entry,
      final List<MistakeQueries.EventRow> events,
      final QuestionRevision revision) {
    if (revision != null) {
      final boolean explained =
          events.stream()
              .anyMatch(
                  event ->
                      event.explanationsFrom() != null && !event.explanationsFrom().isAfter(now));
      return examQuestion(entry.kind(), revision.body(), explained);
    }
    final MistakeSnapshot snapshot = entry.snapshot();
    if (snapshot == null || snapshot.question() == null) {
      return null;
    }
    final MistakeSnapshot.Question question = snapshot.question();
    return new MistakeQuestionView(
        question.prompt(),
        question.options().stream()
            .map(option -> new MistakeOptionView(option.id(), option.text(), option.correct()))
            .toList(),
        question.accepted(),
        question.explanation());
  }

  private static MistakeQuestionView examQuestion(
      final MistakeKind kind, final QuestionBody body, final boolean explained) {
    final List<MistakeOptionView> options = new ArrayList<>();
    if (kind == MistakeKind.TRUE_FALSE) {
      final boolean truth = Boolean.TRUE.equals(body.answerKey().correct());
      options.add(new MistakeOptionView(TRUE_OPTION, "", truth));
      options.add(new MistakeOptionView(FALSE_OPTION, "", !truth));
    } else if (kind == MistakeKind.STATEMENTS) {
      final Map<String, Boolean> truths =
          body.answerKey().statementAnswers().stream()
              .collect(
                  Collectors.toMap(StatementAnswer::statementId, StatementAnswer::statementIsTrue));
      for (final ContentEntry statement : body.content().statements()) {
        options.add(
            new MistakeOptionView(
                statement.id(), statement.text(), truths.getOrDefault(statement.id(), false)));
      }
    } else if (kind == MistakeKind.SINGLE || kind == MistakeKind.MULTIPLE) {
      for (final ContentEntry option : body.content().options()) {
        options.add(
            new MistakeOptionView(
                option.id(),
                option.text(),
                body.answerKey().correctOptionIds().contains(option.id())));
      }
    }
    return new MistakeQuestionView(
        body.prompt(),
        options,
        kind == MistakeKind.FILL_BLANK ? body.answerKey().acceptedAnswers() : List.of(),
        explained ? body.explanation() : null);
  }

  private static MistakeSentenceView sentenceOf(final MistakeSnapshot snapshot) {
    if (snapshot == null || snapshot.sentence() == null) {
      return null;
    }
    final MistakeSnapshot.Sentence sentence = snapshot.sentence();
    return new MistakeSentenceView(
        sentence.text(),
        sentence.translation(),
        sentence.videoId(),
        Objects.requireNonNullElse(sentence.videoTitle(), ""),
        sentence.language(),
        sentence.transcriptId(),
        sentence.startMs(),
        sentence.endMs());
  }

  private Places placesOf(final MistakeQueries.Scope scope, final List<Place> places) {
    final Map<Long, ExamRound> rounds =
        roundRepository.findAllById(idsOf(places, MistakeSource.EXAM)).stream()
            .collect(Collectors.toMap(ExamRound::id, Function.identity()));
    final Map<Long, MistakeQueries.SetName> sets =
        queries.setNames(scope.learnerId(), idsOf(places, MistakeSource.OWN_SET)).stream()
            .collect(Collectors.toMap(MistakeQueries.SetName::id, Function.identity()));
    final Map<Long, Boolean> member =
        rounds.isEmpty()
            ? Map.of()
            : classRoster.placesOf(scope.learnerId()).stream()
                .collect(Collectors.toMap(ClassPlace::classId, ClassPlace::active));
    final Map<Long, ClassHead> classes =
        classRoster.classes(
            rounds.values().stream()
                .flatMap(round -> round.settings().classIds().stream())
                .filter(member::containsKey)
                .distinct()
                .toList());
    return new Places(rounds, sets, member, classes);
  }

  private static List<Long> idsOf(final List<Place> places, final MistakeSource type) {
    return places.stream()
        .filter(place -> place.type() == type)
        .map(place -> Long.valueOf(place.id()))
        .distinct()
        .toList();
  }

  private static MistakeOriginView originOf(
      final Places places,
      final Place place,
      final String title,
      final Instant at,
      final Long attemptId) {
    return switch (place.type()) {
      case EXAM -> {
        final ExamRound round = places.rounds().get(Long.valueOf(place.id()));
        // The class the student is still in, when the round has both.
        final Long classId =
            round == null
                ? null
                : round.settings().classIds().stream()
                    .filter(places.member()::containsKey)
                    .max(Comparator.comparing(places.member()::get))
                    .orElse(null);
        final ClassHead head = classId == null ? null : places.classes().get(classId);
        yield new MistakeOriginView(
            "exam:" + place.id(),
            place.type(),
            round == null ? "" : round.settings().name(),
            head == null ? "" : head.name(),
            head != null && !places.member().get(classId),
            at,
            attemptId == null ? null : attemptId.toString(),
            null);
      }
      case OWN_SET -> {
        final MistakeQueries.SetName set = places.sets().get(Long.valueOf(place.id()));
        yield new MistakeOriginView(
            "ownSet:" + place.id(),
            place.type(),
            set == null ? "" : set.title(),
            set == null ? "" : set.subject(),
            false,
            at,
            null,
            place.id());
      }
      case VIDEO ->
          new MistakeOriginView(
              "video:" + place.id(),
              place.type(),
              Objects.requireNonNullElse(title, ""),
              "",
              false,
              at,
              null,
              null);
    };
  }

  private record Place(MistakeSource type, String id) {}

  private record Places(
      Map<Long, ExamRound> rounds,
      Map<Long, MistakeQueries.SetName> sets,
      Map<Long, Boolean> member,
      Map<Long, ClassHead> classes) {}
}
