package io.trellis.assessment.application.mistake.support;

import io.trellis.assessment.api.MistakeLog;
import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.VideoAnswer;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.view.MarkingAnswer;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.mistake.port.MistakeStore;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ResultChannel;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.mistake.model.MistakeFact;
import io.trellis.assessment.domain.mistake.model.MistakePaper;
import io.trellis.assessment.domain.mistake.model.MistakeSnapshot;
import io.trellis.assessment.domain.mistake.policy.OwnQuestions;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.assessment.domain.selfstudy.model.PracticeOutcome;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeRun;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * What goes into the notebook, from all three sources. Runs inside the caller's transaction, so an
 * answer and its entry are stored together or not at all.
 */
@Component
@RequiredArgsConstructor
public class MistakeRecorder implements MistakeLog {
  private static final String ATTEMPT_KEY = "attempt:";
  private static final String RUN_KEY = "run:";
  private static final String VIDEO_KEY = "video:";
  private static final String SEPARATOR = ":";
  private static final String SENTENCE_DIGEST = "MD5";

  private final MistakeStore store;
  private final PracticeContents contents;
  private final AttemptRepository attemptRepository;
  private final AttemptPapers papers;
  private final GradeRepository gradeRepository;
  private final RoundRepository roundRepository;

  /**
   * The paper as its new release shows it. A guest has no notebook.
   *
   * @param grade the grade the release pins
   */
  public void released(final ExamRound round, final ExamGrade grade, final ExamRelease release) {
    final ExamAttempt attempt = attemptRepository.lockById(grade.attemptId()).orElseThrow();
    if (attempt.taker().isGuest()) {
      return;
    }
    final boolean barred =
        roundRepository.participantsOf(round.id(), List.of(attempt.taker())).stream()
            .anyMatch(RoundParticipant::barred);
    store.savePapers(
        List.of(paperOf(round, attempt.id(), attempt.taker().studentId(), release, grade, barred)));
    store.record(examFacts(round, attempt, release, grade));
  }

  /** Recomputes from when the round's papers may be shown, after the round or a seat changed. */
  public void refresh(final ExamRound round) {
    final List<MistakeStore.PaperRef> recorded = store.papersOfRound(round.id());
    if (recorded.isEmpty()) {
      return;
    }
    final Map<Long, ExamRelease> releases =
        gradeRepository
            .latestReleasesOf(recorded.stream().map(MistakeStore.PaperRef::attemptId).toList())
            .stream()
            .collect(Collectors.toMap(ExamRelease::attemptId, Function.identity()));
    final Map<Long, ExamGrade> grades =
        gradeRepository
            .gradesById(releases.values().stream().map(ExamRelease::gradeId).toList())
            .stream()
            .collect(Collectors.toMap(ExamGrade::id, Function.identity()));
    final Map<Taker, RoundParticipant> seats =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    store.savePapers(
        recorded.stream()
            .filter(paper -> releases.containsKey(paper.attemptId()))
            .map(
                paper -> {
                  final ExamRelease release = releases.get(paper.attemptId());
                  final RoundParticipant seat = seats.get(Taker.student(paper.learnerId()));
                  return paperOf(
                      round,
                      paper.attemptId(),
                      paper.learnerId(),
                      release,
                      grades.get(release.gradeId()),
                      seat != null && seat.barred());
                })
            .toList());
  }

  /** Every question of the run that can be named in the set as it is now. */
  public void practised(final PracticeSet set, final PracticeRun run) {
    final Map<String, PracticeQuestion> questions =
        set.questions().items().stream()
            .collect(Collectors.toMap(PracticeQuestion::id, Function.identity()));
    final List<MistakeFact> facts = new ArrayList<>();
    for (int index = 0; index < run.outcomes().size(); index++) {
      final PracticeOutcome outcome = run.outcomes().get(index);
      final PracticeQuestion question = questions.get(outcome.questionId());
      final Optional<OwnQuestions.Parts> parts =
          question == null ? Optional.empty() : contents.partsOf(question.content());
      if (parts.isEmpty()) {
        continue;
      }
      final MistakeKind kind = OwnQuestions.kindOf(question.kind(), parts.get());
      facts.add(
          new MistakeFact(
              run.learnerId(),
              MistakeSource.OWN_SET,
              set.id() + SEPARATOR + question.id(),
              kind,
              null,
              set.id(),
              question.id(),
              new MistakeSnapshot(
                  OwnQuestions.snapshotOf(parts.get(), kind, question.explanation()), null),
              parts.get().prompt(),
              RUN_KEY + run.id() + SEPARATOR + index,
              outcome.known(),
              null,
              run.practisedAt(),
              MistakeSource.OWN_SET,
              set.id().toString(),
              null,
              null,
              true));
    }
    store.record(facts);
  }

  public void forgetSet(final Long setId) {
    store.forgetSet(setId);
  }

  @Override
  public void record(final VideoAnswer answer) {
    final MistakeAnswer typed =
        answer.typed() == null ? null : new MistakeAnswer(null, answer.typed());
    store.record(
        List.of(
            new MistakeFact(
                answer.userId(),
                MistakeSource.VIDEO,
                answer.videoId() + SEPARATOR + digestOf(answer.sentenceKey()),
                answer.kind(),
                null,
                null,
                null,
                new MistakeSnapshot(
                    null,
                    new MistakeSnapshot.Sentence(
                        answer.sentence(),
                        answer.translation(),
                        answer.videoId(),
                        answer.videoTitle(),
                        answer.language(),
                        answer.transcriptId() == null ? null : answer.transcriptId().toString(),
                        answer.startMs(),
                        answer.endMs())),
                answer.sentence(),
                VIDEO_KEY + answer.answerId(),
                answer.correct(),
                typed,
                answer.answeredAt(),
                MistakeSource.VIDEO,
                answer.videoId(),
                answer.videoTitle(),
                null,
                true)));
  }

  private static MistakePaper paperOf(
      final ExamRound round,
      final Long attemptId,
      final Long learnerId,
      final ExamRelease release,
      final ExamGrade grade,
      final boolean barred) {
    final Map<ResultChannel, Instant> opening =
        // The notebook follows the key, never the marks, so whether more may be written is moot.
        ResultDisclosure.openingTimes(
            release, grade.score(), round, new ResultDisclosure.Seat(barred, true));
    // A question is asked again only with its score and key, the same as the result shows it.
    final Instant score = opening.get(ResultChannel.SCORE);
    final Instant answers = opening.get(ResultChannel.ANSWERS);
    final Instant key = score == null || answers == null ? null : later(score, answers);
    final Instant explanations = opening.get(ResultChannel.EXPLANATIONS);
    return new MistakePaper(
        attemptId,
        round.id(),
        learnerId,
        release.hideIncorrectAnswers(),
        key,
        opening.get(ResultChannel.RESPONSES),
        key == null || explanations == null ? null : later(key, explanations));
  }

  private List<MistakeFact> examFacts(
      final ExamRound round,
      final ExamAttempt attempt,
      final ExamRelease release,
      final ExamGrade grade) {
    final Map<Long, AttemptPapers.Question> questions =
        papers.read(round.questionSetId(), attempt.revision()).questions().stream()
            .collect(
                Collectors.toMap(
                    AttemptPapers.Question::questionRevisionId,
                    Function.identity(),
                    (first, again) -> first));
    final Map<Long, AnswerResponse> responses =
        attemptRepository.answersForMarking(List.of(attempt.id())).stream()
            .filter(answer -> answer.response() != null)
            .collect(Collectors.toMap(MarkingAnswer::questionRevisionId, MarkingAnswer::response));
    final List<MistakeFact> facts = new ArrayList<>();
    for (final GradeItem item : gradeRepository.itemsOf(grade.id())) {
      final AttemptPapers.Question question = questions.get(item.questionRevisionId());
      final Optional<MistakeKind> kind =
          question == null ? Optional.empty() : MistakeFacts.kindOf(question.body());
      if (kind.isEmpty() || item.pending()) {
        continue;
      }
      facts.add(
          new MistakeFact(
              attempt.taker().studentId(),
              MistakeSource.EXAM,
              Objects.toString(item.questionRevisionId()),
              kind.get(),
              item.questionRevisionId(),
              null,
              null,
              null,
              question.body().prompt(),
              ATTEMPT_KEY + attempt.id(),
              item.points().compareTo(item.maxPoints()) >= 0,
              MistakeFacts.answerOf(kind.get(), responses.get(item.questionRevisionId())),
              attempt.handedInAt(),
              MistakeSource.EXAM,
              round.id().toString(),
              null,
              attempt.id(),
              ResultDisclosure.keyMayShow(item, release.hideIncorrectAnswers())));
    }
    return facts;
  }

  private static Instant later(final Instant first, final Instant second) {
    return first.isAfter(second) ? first : second;
  }

  private static String digestOf(final String sentenceKey) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance(SENTENCE_DIGEST)
                  .digest(sentenceKey.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException missing) {
      throw new IllegalStateException(missing);
    }
  }
}
