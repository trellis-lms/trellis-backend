package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.error.AssessmentErrorCode;
import io.trellis.assessment.api.error.LiveRoomLostException;
import io.trellis.assessment.api.live.LiveAnswerAcceptedMessage;
import io.trellis.assessment.api.live.LiveAnswerRefusedMessage;
import io.trellis.assessment.api.live.LiveErrorMessage;
import io.trellis.assessment.api.live.LiveFinishedMessage;
import io.trellis.assessment.api.live.LiveLobbyMessage;
import io.trellis.assessment.api.live.LiveOption;
import io.trellis.assessment.api.live.LiveOptionCount;
import io.trellis.assessment.api.live.LiveOwnResult;
import io.trellis.assessment.api.live.LivePicture;
import io.trellis.assessment.api.live.LivePlayer;
import io.trellis.assessment.api.live.LiveProgressMessage;
import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.live.LiveQuestionClosedMessage;
import io.trellis.assessment.api.live.LiveQuestionClosingMessage;
import io.trellis.assessment.api.live.LiveQuestionOpenMessage;
import io.trellis.assessment.api.live.LiveQuestionPrepareMessage;
import io.trellis.assessment.api.live.LiveRefusalReason;
import io.trellis.assessment.api.live.LiveRemovalReason;
import io.trellis.assessment.api.live.LiveRemovedMessage;
import io.trellis.assessment.api.live.LiveRoomPausedMessage;
import io.trellis.assessment.api.live.LiveServerMessageType;
import io.trellis.assessment.api.live.LiveSnapshotMessage;
import io.trellis.assessment.api.live.LiveStanding;
import io.trellis.assessment.application.livechallenge.mapper.LiveChallengeMapper;
import io.trellis.assessment.application.livechallenge.port.LiveLink;
import io.trellis.assessment.application.livechallenge.usecase.room.ClosedLiveQuestion;
import io.trellis.assessment.application.livechallenge.usecase.room.LoadedLiveRoom;
import io.trellis.assessment.application.livechallenge.usecase.room.SeatedLivePlayers;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveMove;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveQuestionSlot;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.assessment.domain.livechallenge.model.LiveStep;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import io.trellis.assessment.domain.livechallenge.policy.LiveQuestions;
import io.trellis.assessment.domain.livechallenge.policy.LiveRanking;
import io.trellis.assessment.domain.livechallenge.policy.LiveScoring;
import io.trellis.assessment.domain.livechallenge.policy.LiveStateMachine;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;

/**
 * One live room. A single thread owns all of its state and takes commands from one queue, so
 * nothing here is locked: answers of a burst are stored as one batch, and every database write runs
 * outside any send. Sends only queue ({@link LiveLink}), so a slow connection cannot stall the
 * room.
 */
@Slf4j
class Room implements Runnable {
  private static final String COMPONENT = "live-challenge-room";
  private static final int BATCH = 200;
  private static final Duration POLL = Duration.ofMillis(100);
  private static final Duration SAY_AT_MOST_EVERY = Duration.ofMillis(250);
  private static final Duration SEEN_EVERY = Duration.ofSeconds(30);
  private static final Duration RETRY_AFTER = Duration.ofSeconds(1);
  private static final int MAX_HOST_LINKS = 3;
  private static final int LEADERBOARD = 5;

  private final Long id;
  private final RoomDependencies deps;
  private final BiConsumer<Long, Room> onEnd;
  private final LinkedBlockingQueue<RoomCommand> queue = new LinkedBlockingQueue<>();
  private final CountDownLatch ended = new CountDownLatch(1);
  private boolean closed;

  // Everything below belongs to the room's thread.
  private final RoomPictures pictures;
  private final Map<Long, RoomPlayer> players = new LinkedHashMap<>();
  private final Set<LiveLink> hosts = new LinkedHashSet<>();
  private final Map<Long, List<String>> answered = new LinkedHashMap<>();
  private LiveChallenge room;
  private Map<Integer, QuestionBody> bodies;
  private Map<Integer, LiveQuestionSlot> slots;
  private Revealed revealed;
  private Instant opensAt;
  private Instant openedAt;
  private Instant closesAt;
  private Instant cutoff;
  // When the reveal moves on by itself; null while held or outside a reveal.
  private Instant nextAt;
  private Instant retryAt = Instant.MIN;
  private Instant hostGoneSince;
  private Instant seenAt = Instant.MIN;
  private Instant lobbySaidAt = Instant.MIN;
  private Instant progressSaidAt = Instant.MIN;
  private boolean lobbyChanged;
  private boolean progressChanged;
  private boolean duePosted;
  private boolean finishAfterClose;
  private boolean done;
  private int endCode = LiveProtocol.CLOSE_ROOM_OVER;

  Room(final Long id, final RoomDependencies deps, final BiConsumer<Long, Room> onEnd) {
    this.id = id;
    this.deps = deps;
    this.onEnd = onEnd;
    this.pictures =
        new RoomPictures(deps.mediaLinks(), deps.properties().pictureLinkTtl(), deps.clock());
  }

  /** False once the room has ended; the caller then asks for a new one. */
  synchronized boolean offer(final RoomCommand command) {
    if (closed) {
      return false;
    }
    queue.add(command);
    return true;
  }

  int queued() {
    return queue.size();
  }

  boolean awaitEnd(final Duration timeout) throws InterruptedException {
    return ended.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  public void run() {
    try {
      if (load()) {
        serve();
      }
    } catch (final InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      endCode = LiveProtocol.CLOSE_RESTART;
    } catch (final RuntimeException failed) {
      log.error("Live room {} stopped", id, failed);
      endCode = LiveProtocol.CLOSE_RESTART;
    } finally {
      release();
    }
  }

  private void serve() throws InterruptedException {
    final List<RoomCommand> batch = new ArrayList<>(BATCH);
    while (!done) {
      final RoomCommand first = queue.poll(POLL.toMillis(), TimeUnit.MILLISECONDS);
      if (first != null) {
        batch.add(first);
        queue.drainTo(batch, BATCH - 1);
        handle(batch);
        batch.clear();
      }
      if (!done) {
        guarded(null, this::tick);
        guarded(null, this::sayChanges);
      }
    }
  }

  private void release() {
    final List<RoomCommand> left = new ArrayList<>();
    synchronized (this) {
      closed = true;
      queue.drainTo(left);
    }
    onEnd.accept(id, this);
    left.forEach(
        command -> {
          if (command instanceof RoomCommand.Join join) {
            join.link().close(endCode);
          }
        });
    hosts.forEach(link -> link.close(endCode));
    players.values().stream()
        .map(player -> player.link)
        .filter(Objects::nonNull)
        .forEach(link -> link.close(endCode));
    ended.countDown();
  }

  private boolean load() {
    final LoadedLiveRoom loaded;
    try {
      loaded = deps.load().execute(system(), id).orElse(null);
    } catch (final RuntimeException failed) {
      log.warn("Live room {} could not be loaded", id, failed);
      endCode = LiveProtocol.CLOSE_RESTART;
      return false;
    }
    if (loaded == null) {
      return false;
    }

    room = loaded.room();
    bodies = loaded.bodies();
    slots = new LinkedHashMap<>();
    loaded.slots().forEach(slot -> slots.put(slot.position(), slot));
    final Map<Long, String> names =
        deps.nameThem()
            .execute(
                system(), loaded.participants().stream().map(LiveParticipant::studentId).toList());
    loaded
        .participants()
        .forEach(
            participant ->
                players.put(
                    participant.studentId(),
                    new RoomPlayer(participant, names.getOrDefault(participant.studentId(), ""))));
    hostGoneSince = now();

    if (room.phase() == LiveChallengePhase.PREPARE) {
      opensAt = now().plus(deps.properties().prepareTime());
    }
    if (room.phase() == LiveChallengePhase.REVEAL) {
      // Someone arriving at the reveal is still shown the question.
      final LiveQuestionSlot asked = slots.get(room.position());
      openedAt = asked.openedAt();
      closesAt = asked.closesAt();
      if (loaded.voided()) {
        deps.metrics().voided();
      }
      loaded.answers().forEach(answer -> answered.put(answer.studentId(), answer.choices()));
      revealed = reveal(loaded.answers());
    }
    return true;
  }

  private void handle(final List<RoomCommand> batch) {
    final List<RoomCommand.Join> joins = new ArrayList<>();
    final List<RoomCommand.Answer> answers = new ArrayList<>();
    for (final RoomCommand command : batch) {
      if (done) {
        if (command instanceof RoomCommand.Join join) {
          join.link().close(endCode);
        }
        continue;
      }
      if (command instanceof RoomCommand.Join join) {
        flushAnswers(answers);
        joins.add(join);
      } else if (command instanceof RoomCommand.Answer answer) {
        flushJoins(joins);
        answers.add(answer);
      } else {
        flushJoins(joins);
        flushAnswers(answers);
        if (!done) {
          handleOne(command);
        }
      }
    }
    flushJoins(joins);
    flushAnswers(answers);
  }

  private void flushJoins(final List<RoomCommand.Join> joins) {
    if (joins.isEmpty() || done) {
      return;
    }
    final List<LiveLink> links = joins.stream().map(RoomCommand.Join::link).toList();
    joins.clear();
    guarded(
        null,
        () -> {
          try {
            join(links);
          } catch (final RuntimeException failed) {
            links.forEach(link -> link.close(LiveProtocol.CLOSE_RESTART));
            throw failed;
          }
        });
  }

  private void flushAnswers(final List<RoomCommand.Answer> answers) {
    if (answers.isEmpty() || done) {
      return;
    }
    final List<RoomCommand.Answer> batch = List.copyOf(answers);
    answers.clear();
    guarded(null, () -> answer(batch));
  }

  private void handleOne(final RoomCommand command) {
    switch (command) {
      case RoomCommand.Leave leave -> guarded(null, () -> leave(leave));
      case RoomCommand.Host host -> guarded(host.link(), () -> host(host));
      case RoomCommand.RemovePlayer removal -> guarded(removal.link(), () -> remove(removal));
      case RoomCommand.Due due -> guarded(null, () -> due(due));
      case RoomCommand.Expire expire -> guarded(null, () -> expire());
      case RoomCommand.Stop stop -> {
        done = true;
        endCode = LiveProtocol.CLOSE_RESTART;
      }
      case RoomCommand.Join join -> throw new IllegalStateException();
      case RoomCommand.Answer answer -> throw new IllegalStateException();
    }
  }

  /** A failing command must not end the room; only losing it to another process does. */
  private void guarded(final LiveLink asker, final Runnable action) {
    try {
      action.run();
    } catch (final LiveRoomLostException lost) {
      log.warn("Live room {} is no longer this process's", id);
      done = true;
      endCode = LiveProtocol.CLOSE_RESTART;
    } catch (final RuntimeException failed) {
      log.warn("A command of live room {} failed", id, failed);
      retryAt = now().plus(RETRY_AFTER);
      if (asker != null) {
        send(
            asker,
            LiveServerMessageType.ERROR,
            new LiveErrorMessage(AssessmentErrorCode.LIVE_CHALLENGE_UNAVAILABLE.code()));
        sendSnapshot(asker);
      }
    }
  }

  private void join(final List<LiveLink> links) {
    final List<LiveLink> arrived = new ArrayList<>();
    final Map<Long, LiveLink> asking = new LinkedHashMap<>();
    for (final LiveLink link : links) {
      if (!link.isOpen()) {
        continue;
      }
      if (link.role() == LiveRole.HOST) {
        if (link.personId().equals(room.ownerId())) {
          addHost(link);
          arrived.add(link);
        } else {
          link.close(LiveProtocol.CLOSE_REMOVED);
        }
      } else {
        final LiveLink earlier = asking.put(link.personId(), link);
        if (earlier != null) {
          earlier.close(LiveProtocol.CLOSE_REPLACED);
        }
      }
    }
    if (!asking.isEmpty()) {
      arrived.addAll(seat(asking));
    }
    // Held while no teacher was here; the first one back gets the whole reveal time.
    final boolean released = nextAt == null && schedule();
    arrived.forEach(this::sendSnapshot);
    if (released) {
      sayPause(Set.copyOf(arrived));
    }
    lobbyChanged |= !arrived.isEmpty();
  }

  private void addHost(final LiveLink link) {
    hosts.add(link);
    if (hosts.size() > MAX_HOST_LINKS) {
      final LiveLink oldest = hosts.iterator().next();
      hosts.remove(oldest);
      oldest.close(LiveProtocol.CLOSE_REPLACED);
    }
    hostGoneSince = null;
    markTeacherSeen();
  }

  /** True when the room is now set to move on by itself. */
  private boolean schedule() {
    final boolean moving =
        room.phase() == LiveChallengePhase.REVEAL
            && !room.paused()
            && !hosts.isEmpty()
            && !finishAfterClose;
    nextAt = moving ? now().plus(deps.properties().revealTime()) : null;
    return moving;
  }

  /**
   * @param told those who learn it from their snapshot
   */
  private void sayPause(final Set<LiveLink> told) {
    final String message = deps.codec().write(new LiveRoomPausedMessage(room.paused(), nextAt));
    Stream.concat(hosts.stream(), players.values().stream().map(player -> player.link))
        .filter(link -> link != null && !told.contains(link))
        .forEach(link -> link.send(LiveServerMessageType.ROOM_PAUSED, message));
  }

  private void pause(final boolean paused, final LiveLink asker) {
    if (room.paused() == paused) {
      sendSnapshot(asker);
      return;
    }
    deps.pause().execute(teacher(), id, room.epoch(), paused);
    room = room.toBuilder().paused(paused).build();
    schedule();
    sayPause(Set.of());
  }

  private List<LiveLink> seat(final Map<Long, LiveLink> asking) {
    final SeatedLivePlayers seats =
        deps.seat()
            .execute(system(), id, room.epoch(), room.classId(), List.copyOf(asking.keySet()));
    final List<LiveLink> seated = new ArrayList<>();
    asking.forEach(
        (studentId, link) -> {
          if (seats.notInClass().contains(studentId)) {
            turnAway(link, LiveRemovalReason.LEFT_CLASS);
          } else if (seats.removed().contains(studentId)) {
            turnAway(link, LiveRemovalReason.BY_TEACHER);
          } else if (seats.noSeat().contains(studentId)) {
            send(
                link,
                LiveServerMessageType.ERROR,
                new LiveErrorMessage(AssessmentErrorCode.LIVE_CHALLENGE_FULL.code()));
            turnAway(link, LiveRemovalReason.ROOM_FULL);
          } else {
            final RoomPlayer player =
                players.computeIfAbsent(
                    studentId,
                    key ->
                        new RoomPlayer(
                            seats.seated().get(key), seats.names().getOrDefault(key, "")));
            if (player.link != null) {
              player.link.close(LiveProtocol.CLOSE_REPLACED);
            }
            player.link = link;
            player.droppedAt = null;
            seated.add(link);
          }
        });
    return seated;
  }

  private void turnAway(final LiveLink link, final LiveRemovalReason reason) {
    send(link, LiveServerMessageType.REMOVED, new LiveRemovedMessage(reason));
    link.close(LiveProtocol.CLOSE_REMOVED);
  }

  private void leave(final RoomCommand.Leave leave) {
    final LiveLink link = leave.link();
    if (hosts.remove(link)) {
      if (hosts.isEmpty()) {
        hostGoneSince = leave.at();
        if (nextAt != null) {
          nextAt = null;
          sayPause(Set.of());
        }
        markTeacherSeen();
      }
      return;
    }
    final RoomPlayer player = players.get(link.personId());
    if (player != null && player.link == link) {
      player.link = null;
      player.droppedAt = leave.at();
      lobbyChanged = true;
      progressChanged = true;
    }
  }

  private void markTeacherSeen() {
    seenAt = now();
    deps.teacherSeen().execute(system(), id, room.epoch());
  }

  private void host(final RoomCommand.Host host) {
    if (!hosts.contains(host.link())) {
      return;
    }
    final LiveStep step =
        LiveStateMachine.step(
            room.phase(),
            room.position(),
            room.questionCount(),
            host.move(),
            host.seenPhase(),
            host.seenPosition() == null ? -1 : host.seenPosition());
    final RequestContext teacher = teacher();
    switch (step) {
      case PREPARE_NEXT -> prepare(teacher);
      case CLOSE_QUESTION -> enterClosing(now().plus(deps.properties().closingGrace()));
      case CLOSE_AND_FINISH -> {
        finishAfterClose = true;
        if (room.phase() == LiveChallengePhase.OPEN) {
          enterClosing(now().plus(deps.properties().closingGrace()));
        }
      }
      case FINISH -> finish(teacher, LiveChallengePhase.FINISHED);
      case CANCEL -> finish(teacher, LiveChallengePhase.CANCELLED);
      case PAUSE -> pause(true, host.link());
      case RESUME -> pause(false, host.link());
      case NONE -> sendSnapshot(host.link());
    }
  }

  private void remove(final RoomCommand.RemovePlayer removal) {
    if (!hosts.contains(removal.link())) {
      return;
    }
    final RoomPlayer player = players.get(removal.studentId());
    if (player == null
        || player.removed()
        || !deps.remove().execute(teacher(), id, room.epoch(), player.studentId)) {
      sendSnapshot(removal.link());
      return;
    }
    markRemoved(player);
    answered.remove(player.studentId);
    if (player.link != null) {
      turnAway(player.link, LiveRemovalReason.BY_TEACHER);
      player.link = null;
    }
    lobbyChanged = true;
    progressChanged = true;
  }

  private void due(final RoomCommand.Due due) {
    duePosted = false;
    if (due.position() != room.position()) {
      return;
    }
    switch (due.deadline()) {
      case OPEN -> {
        if (room.phase() == LiveChallengePhase.PREPARE) {
          open();
        }
      }
      case TIME_UP -> {
        if (room.phase() == LiveChallengePhase.OPEN) {
          enterClosing(closesAt.plus(deps.properties().closingGrace()));
        }
      }
      case CLOSE -> {
        if (room.phase() == LiveChallengePhase.CLOSING) {
          close();
        }
      }
      case ADVANCE -> advance();
    }
  }

  /** What a press of next would do; a pause or a click since it was posted cancels it. */
  private void advance() {
    if (nextAt == null || now().isBefore(nextAt)) {
      return;
    }
    final LiveStep step =
        LiveStateMachine.step(
            room.phase(),
            room.position(),
            room.questionCount(),
            LiveMove.NEXT,
            LiveChallengePhase.REVEAL,
            room.position());
    if (step == LiveStep.PREPARE_NEXT) {
      prepare(system());
    } else if (step == LiveStep.FINISH) {
      finish(system(), LiveChallengePhase.FINISHED);
    }
  }

  /** Turns passed deadlines into commands, behind whatever arrived before them. */
  private void tick() {
    final Instant now = now();
    if (now.isBefore(retryAt)) {
      return;
    }
    if (!duePosted) {
      if (room.phase() == LiveChallengePhase.PREPARE && !now.isBefore(opensAt)) {
        post(RoomCommand.Deadline.OPEN);
      } else if (room.phase() == LiveChallengePhase.OPEN && now.isAfter(closesAt)) {
        post(RoomCommand.Deadline.TIME_UP);
      } else if (room.phase() == LiveChallengePhase.CLOSING && !now.isBefore(cutoff)) {
        post(RoomCommand.Deadline.CLOSE);
      } else if (nextAt != null && !now.isBefore(nextAt)) {
        post(RoomCommand.Deadline.ADVANCE);
      }
    }
    if (room.phase() == LiveChallengePhase.OPEN && everyoneAnswered()) {
      enterClosing(now);
    }
    final boolean abandoned =
        hostGoneSince != null && now.isAfter(hostGoneSince.plus(deps.properties().hostGrace()));
    if (!finishAfterClose
        && (abandoned || now.isAfter(room.createdAt().plus(deps.properties().maxLifetime())))) {
      retryAt = now.plus(RETRY_AFTER);
      offer(new RoomCommand.Expire());
    }
    if (!hosts.isEmpty() && now.isAfter(seenAt.plus(SEEN_EVERY))) {
      markTeacherSeen();
    }
  }

  private void post(final RoomCommand.Deadline deadline) {
    duePosted = offer(new RoomCommand.Due(deadline, room.position()));
  }

  private void expire() {
    if (room.phase() == LiveChallengePhase.OPEN || room.phase() == LiveChallengePhase.CLOSING) {
      finishAfterClose = true;
      enterClosing(now().plus(deps.properties().closingGrace()));
      return;
    }
    finish(
        system(),
        room.phase() == LiveChallengePhase.LOBBY
            ? LiveChallengePhase.CANCELLED
            : LiveChallengePhase.FINISHED);
  }

  private void prepare(final RequestContext ctx) {
    final int position = room.position() + 1;
    final Set<Long> members =
        deps.prepare().execute(ctx, id, room.epoch(), position, room.classId());
    moveTo(LiveChallengePhase.PREPARE, position);
    players.values().stream()
        .filter(player -> !player.removed() && !members.contains(player.studentId))
        .forEach(this::leftClass);
    answered.clear();
    revealed = null;
    openedAt = null;
    closesAt = null;
    cutoff = null;
    nextAt = null;
    duePosted = false;
    opensAt = now().plus(deps.properties().prepareTime());
    broadcast(LiveServerMessageType.QUESTION_PREPARE, prepareMessage());
  }

  private void leftClass(final RoomPlayer player) {
    markRemoved(player);
    if (player.link != null) {
      turnAway(player.link, LiveRemovalReason.LEFT_CLASS);
      player.link = null;
    }
    lobbyChanged = true;
  }

  private void markRemoved(final RoomPlayer player) {
    final LiveParticipant standing = player.standing;
    player.standing =
        new LiveParticipant(
            standing.studentId(),
            standing.points(),
            standing.correctCount(),
            standing.joinedAt(),
            now());
  }

  private void open() {
    final Instant opened = now();
    final Instant closing = opened.plusSeconds(room.rules().secondsPerQuestion());
    deps.open().execute(system(), id, room.epoch(), room.position(), opened, closing);
    openedAt = opened;
    closesAt = closing;
    moveTo(LiveChallengePhase.OPEN, room.position());
    broadcast(LiveServerMessageType.QUESTION_OPEN, openMessage());
    progressChanged = true;
  }

  private void enterClosing(final Instant until) {
    if (room.phase() != LiveChallengePhase.OPEN) {
      return;
    }
    cutoff =
        until.isBefore(closesAt.plus(deps.properties().closingGrace()))
            ? until
            : closesAt.plus(deps.properties().closingGrace());
    moveTo(LiveChallengePhase.CLOSING, room.position());
    duePosted = false;
    broadcast(
        LiveServerMessageType.QUESTION_CLOSING,
        new LiveQuestionClosingMessage(room.position(), false));
    // The reveal accepts a room still recorded as open, so a failure here costs nothing.
    deps.beginClosing().execute(system(), id, room.epoch(), room.position());
  }

  private void close() {
    final ClosedLiveQuestion result;
    try {
      result = deps.close().execute(system(), id, room.epoch(), room.position());
    } catch (final LiveRoomLostException lost) {
      throw lost;
    } catch (final RuntimeException failed) {
      // Points that are not saved are never shown: stay closing and try again.
      broadcast(
          LiveServerMessageType.QUESTION_CLOSING,
          new LiveQuestionClosingMessage(room.position(), true));
      throw failed;
    }
    result
        .participants()
        .forEach(
            participant -> {
              final RoomPlayer player = players.get(participant.studentId());
              if (player != null) {
                player.standing = participant;
              }
            });
    slots.computeIfPresent(
        room.position(),
        (position, slot) ->
            new LiveQuestionSlot(
                position, slot.questionRevisionId(), openedAt, closesAt, now(), false));
    moveTo(LiveChallengePhase.REVEAL, room.position());
    revealed = reveal(result.answers());
    schedule();
    sendRevealed();
    if (finishAfterClose) {
      // Cleared first: if ending fails, the expiry check must still be able to end the room.
      finishAfterClose = false;
      finish(system(), LiveChallengePhase.FINISHED);
    }
  }

  private void finish(final RequestContext ctx, final LiveChallengePhase end) {
    deps.finish().execute(ctx, id, room.epoch(), end);
    moveTo(end, room.position());
    final List<LiveStanding> board = standings(Map.of());
    final List<LiveStanding> shown = shownToPlayers(board);
    final String full =
        deps.codec().shared(new LiveFinishedMessage(end, board.size(), board, 0, null));
    final String top =
        deps.codec()
            .shared(
                new LiveFinishedMessage(
                    end, board.size(), shown, moreAtLastRank(shown, board), null));
    final Map<Long, Integer> ranks = ranks();
    hosts.forEach(link -> link.send(LiveServerMessageType.ROOM_FINISHED, full));
    forEachPlayer(
        (player, link) ->
            link.send(
                LiveServerMessageType.ROOM_FINISHED,
                deps.codec().with(top, ownResult(player, ranks))));
    done = true;
    endCode = LiveProtocol.CLOSE_ROOM_OVER;
  }

  private void answer(final List<RoomCommand.Answer> batch) {
    final List<RoomCommand.Answer> waiting = new ArrayList<>();
    final Map<Long, LiveSubmission> submissions = new LinkedHashMap<>();
    for (final RoomCommand.Answer command : batch) {
      final LiveRefusalReason refusal = refusalOf(command);
      final Long studentId = command.link().personId();
      if (refusal != null) {
        refuse(command, refusal);
      } else if (answered.containsKey(studentId)) {
        confirm(command, answered.get(studentId));
      } else {
        submissions.putIfAbsent(studentId, submissionOf(studentId, command));
        waiting.add(command);
      }
    }
    if (submissions.isEmpty()) {
      return;
    }

    try {
      deps.store()
          .execute(system(), id, room.epoch(), room.position(), List.copyOf(submissions.values()))
          .forEach(stored -> answered.put(stored.studentId(), stored.choices()));
    } catch (final LiveRoomLostException lost) {
      throw lost;
    } catch (final RuntimeException failed) {
      waiting.forEach(command -> refuse(command, LiveRefusalReason.NOT_STORED));
      throw failed;
    }
    for (final RoomCommand.Answer command : waiting) {
      final List<String> stored = answered.get(command.link().personId());
      if (stored == null) {
        refuse(command, LiveRefusalReason.NOT_STORED);
      } else {
        confirm(command, stored);
        deps.metrics().confirmed(Duration.between(command.arrivedAt(), now()));
      }
    }
    progressChanged = true;
    if (room.phase() == LiveChallengePhase.OPEN && everyoneAnswered()) {
      enterClosing(now());
    }
  }

  private LiveRefusalReason refusalOf(final RoomCommand.Answer command) {
    final RoomPlayer player = players.get(command.link().personId());
    if (command.link().role() != LiveRole.PLAYER || player == null || player.removed()) {
      return LiveRefusalReason.NOT_PLAYER;
    }
    if (command.position() == null || command.choices() == null) {
      return LiveRefusalReason.INVALID;
    }
    if (command.position() < room.position()) {
      return LiveRefusalReason.TOO_LATE;
    }
    if (command.position() > room.position()
        || room.phase() == LiveChallengePhase.LOBBY
        || room.phase() == LiveChallengePhase.PREPARE) {
      return LiveRefusalReason.NOT_OPEN;
    }
    if (answered.containsKey(player.studentId)) {
      return null;
    }
    final boolean accepting =
        room.phase() == LiveChallengePhase.OPEN
                && !command.arrivedAt().isAfter(closesAt.plus(deps.properties().closingGrace()))
            || room.phase() == LiveChallengePhase.CLOSING && !command.arrivedAt().isAfter(cutoff);
    if (!accepting) {
      return LiveRefusalReason.TOO_LATE;
    }
    if (command.arrivedAt().isBefore(openedAt)) {
      return LiveRefusalReason.NOT_OPEN;
    }
    return LiveQuestions.fits(body(), command.choices()) ? null : LiveRefusalReason.INVALID;
  }

  private LiveSubmission submissionOf(final Long studentId, final RoomCommand.Answer command) {
    final long limit = Duration.ofSeconds(room.rules().secondsPerQuestion()).toMillis();
    final int time =
        (int) Math.clamp(Duration.between(openedAt, command.arrivedAt()).toMillis(), 0L, limit);
    final boolean correct = LiveQuestions.correct(body(), command.choices());
    return new LiveSubmission(
        room.position(),
        studentId,
        List.copyOf(command.choices()),
        time,
        correct,
        LiveScoring.points(correct, time, limit, room.rules().speedPoints()),
        command.arrivedAt());
  }

  private void confirm(final RoomCommand.Answer command, final List<String> choices) {
    send(
        command.link(),
        LiveServerMessageType.ANSWER_ACCEPTED,
        new LiveAnswerAcceptedMessage(command.position(), choices));
  }

  private void refuse(final RoomCommand.Answer command, final LiveRefusalReason reason) {
    send(
        command.link(),
        LiveServerMessageType.ANSWER_REFUSED,
        new LiveAnswerRefusedMessage(command.position(), reason));
  }

  /** Everyone connected, or dropped a moment ago and probably on the way back. */
  private boolean everyoneAnswered() {
    if (answered.isEmpty()) {
      return false;
    }
    final Instant stillExpected = now().minus(deps.properties().dropGrace());
    return players.values().stream()
        .filter(player -> !player.removed())
        .filter(
            player ->
                player.link != null
                    || player.droppedAt != null && player.droppedAt.isAfter(stillExpected))
        .allMatch(player -> answered.containsKey(player.studentId));
  }

  private void sayChanges() {
    final Instant now = now();
    if (lobbyChanged && !now.isBefore(lobbySaidAt.plus(SAY_AT_MOST_EVERY))) {
      lobbyChanged = false;
      lobbySaidAt = now;
      final String forHosts = deps.codec().write(lobby(LiveRole.HOST));
      hosts.forEach(link -> link.send(LiveServerMessageType.LOBBY_CHANGED, forHosts));
      if (room.phase() == LiveChallengePhase.LOBBY) {
        final String forPlayers = deps.codec().write(lobby(LiveRole.PLAYER));
        forEachPlayer((player, link) -> link.send(LiveServerMessageType.LOBBY_CHANGED, forPlayers));
      }
    }
    final boolean answering =
        room.phase() == LiveChallengePhase.OPEN || room.phase() == LiveChallengePhase.CLOSING;
    if (progressChanged && answering && !now.isBefore(progressSaidAt.plus(SAY_AT_MOST_EVERY))) {
      progressChanged = false;
      progressSaidAt = now;
      final String progress = deps.codec().write(progress());
      hosts.forEach(link -> link.send(LiveServerMessageType.QUESTION_PROGRESS, progress));
    }
  }

  private Revealed reveal(final List<LiveSubmission> answers) {
    final QuestionBody body = body();
    final boolean voided = slots.get(room.position()).voided();
    final List<LiveSubmission> counted =
        answers.stream().filter(answer -> !players.get(answer.studentId()).removed()).toList();
    final List<LiveOptionCount> counts =
        LiveQuestions.choiceIds(body).stream()
            .map(
                choice ->
                    new LiveOptionCount(
                        choice,
                        (int)
                            counted.stream()
                                .filter(answer -> answer.choices().contains(choice))
                                .count()))
            .toList();
    final Map<Long, LiveSubmission> own = new LinkedHashMap<>();
    counted.forEach(answer -> own.put(answer.studentId(), answer));
    return new Revealed(body, voided, counts, counted.size(), own);
  }

  private LiveQuestionClosedMessage closedMessage(final LiveRole role) {
    final QuestionBody body = revealed.body();
    final boolean last = room.position() == room.questionCount();
    final List<LiveStanding> all = standings(earnedNow());
    final List<LiveStanding> board = role == LiveRole.HOST ? all : shownToPlayers(all);
    return new LiveQuestionClosedMessage(
        room.position(),
        revealed.voided(),
        last,
        revealed.voided() ? List.of() : LiveQuestions.correctChoices(body),
        revealed.voided() ? null : body.explanation(),
        revealed.counts(),
        revealed.answeredCount(),
        all.size(),
        board,
        moreAtLastRank(board, all),
        null,
        revealed.voided() ? List.of() : pictures.ofExplanation(body),
        last ? List.of() : pictures.ofPrompt(bodies.get(room.position() + 1)),
        room.paused(),
        nextAt);
  }

  private void sendRevealed() {
    final String forHosts = deps.codec().shared(closedMessage(LiveRole.HOST));
    final String forPlayers = deps.codec().shared(closedMessage(LiveRole.PLAYER));
    final Map<Long, Integer> ranks = ranks();
    hosts.forEach(link -> link.send(LiveServerMessageType.QUESTION_CLOSED, forHosts));
    forEachPlayer(
        (player, link) ->
            link.send(
                LiveServerMessageType.QUESTION_CLOSED,
                deps.codec().with(forPlayers, ownResult(player, ranks))));
  }

  private LiveOwnResult ownResult(final RoomPlayer player, final Map<Long, Integer> ranks) {
    final int points = player.standing.points();
    final Integer rank = ranks.get(player.studentId);
    // A room can end with no question revealed: from the lobby, or while one is being prepared.
    if (revealed == null) {
      return new LiveOwnResult(List.of(), false, 0, points, rank, null);
    }

    final LiveSubmission answer = revealed.own().get(player.studentId);
    return new LiveOwnResult(
        answer == null ? List.of() : answer.choices(),
        !revealed.voided() && answer != null && answer.correct(),
        revealed.voided() || answer == null ? 0 : answer.points(),
        points,
        rank,
        previousRanks().get(player.studentId));
  }

  private LiveQuestionPrepareMessage prepareMessage() {
    final QuestionBody body = body();
    final List<LivePicture> announced = new ArrayList<>(pictures.ofPrompt(body));
    announced.addAll(pictures.ofOptions(body, seed()));
    return new LiveQuestionPrepareMessage(
        room.position(), room.questionCount(), body.type(), body.prompt(), opensAt, announced);
  }

  private LiveQuestionOpenMessage openMessage() {
    final QuestionBody body = body();
    final List<LiveOption> options = new ArrayList<>(LiveChallengeMapper.toOptions(body));
    if (body.type() != QuestionType.TRUE_FALSE) {
      Collections.shuffle(options, new Random(seed()));
    }
    final List<LivePicture> shown = new ArrayList<>(pictures.ofPrompt(body));
    shown.addAll(pictures.ofOptions(body, seed()));
    return new LiveQuestionOpenMessage(
        room.position(),
        room.questionCount(),
        body.type(),
        body.prompt(),
        options,
        openedAt,
        closesAt,
        shown);
  }

  /** The same for everyone in the room, and after a restart. */
  private long seed() {
    return id * (LiveRules.MAX_QUESTIONS + 1L) + room.position();
  }

  private LiveProgressMessage progress() {
    return new LiveProgressMessage(
        room.position(),
        answered.size(),
        connectedCount(),
        answered.keySet().stream().map(String::valueOf).toList());
  }

  private int connectedCount() {
    return (int) players.values().stream().filter(player -> player.link != null).count();
  }

  private LiveLobbyMessage lobby(final LiveRole role) {
    // Classmates' names reach a player only while waiting, and never with a hidden board.
    final boolean named =
        role == LiveRole.HOST
            || room.rules().showLeaderboard() && room.phase() == LiveChallengePhase.LOBBY;
    final List<LivePlayer> listed =
        players.values().stream()
            .filter(player -> named)
            .filter(player -> !player.removed())
            .map(
                player ->
                    new LivePlayer(
                        player.studentId.toString(),
                        player.name,
                        player.link != null,
                        role == LiveRole.HOST ? player.standing.points() : 0))
            .toList();
    final int seated = (int) players.values().stream().filter(player -> !player.removed()).count();
    return new LiveLobbyMessage(seated, connectedCount(), listed);
  }

  /**
   * The places before the current question's points: empty on the first question, and without those
   * who joined after the previous one closed.
   */
  private Map<Long, Integer> previousRanks() {
    final LiveQuestionSlot before = slots.get(room.position() - 1);
    if (before == null || before.closedAt() == null) {
      return Map.of();
    }
    final List<LiveParticipant> earlier =
        players.values().stream()
            .map(player -> player.standing)
            .filter(standing -> !standing.joinedAt().isAfter(before.closedAt()))
            .map(this::withoutCurrentPoints)
            .toList();
    final Map<Long, Integer> ranks = new LinkedHashMap<>();
    LiveRanking.rank(earlier)
        .forEach(place -> ranks.put(place.participant().studentId(), place.rank()));
    return ranks;
  }

  private LiveParticipant withoutCurrentPoints(final LiveParticipant standing) {
    final LiveSubmission answer =
        revealed == null || revealed.voided() ? null : revealed.own().get(standing.studentId());
    return answer == null
        ? standing
        : new LiveParticipant(
            standing.studentId(),
            standing.points() - answer.points(),
            standing.correctCount(),
            standing.joinedAt(),
            standing.removedAt());
  }

  /** Empty for a voided question: it added nothing. */
  private Map<Long, Integer> earnedNow() {
    if (revealed.voided()) {
      return Map.of();
    }
    final Map<Long, Integer> earned = new LinkedHashMap<>();
    revealed.own().forEach((studentId, answer) -> earned.put(studentId, answer.points()));
    return earned;
  }

  private List<LiveStanding> standings(final Map<Long, Integer> earned) {
    final Map<Long, Integer> previous = previousRanks();
    return LiveRanking.rank(players.values().stream().map(player -> player.standing).toList())
        .stream()
        .map(
            place -> {
              final RoomPlayer player = players.get(place.participant().studentId());
              return new LiveStanding(
                  player.studentId.toString(),
                  player.name,
                  place.participant().points(),
                  place.rank(),
                  earned.getOrDefault(player.studentId, 0),
                  previous.get(player.studentId));
            })
        .sorted(
            Comparator.comparingInt(LiveStanding::rank)
                .thenComparing(LiveStanding::name)
                .thenComparing(LiveStanding::playerId))
        .toList();
  }

  private Map<Long, Integer> ranks() {
    final Map<Long, Integer> ranks = new LinkedHashMap<>();
    LiveRanking.rank(players.values().stream().map(player -> player.standing).toList())
        .forEach(place -> ranks.put(place.participant().studentId(), place.rank()));
    return ranks;
  }

  private static List<LiveStanding> top(final List<LiveStanding> board) {
    return board.stream().limit(LEADERBOARD).toList();
  }

  /** How many players past the shown ones share the last shown place. */
  private static int moreAtLastRank(final List<LiveStanding> shown, final List<LiveStanding> all) {
    if (shown.isEmpty()) {
      return 0;
    }
    final int last = shown.getLast().rank();
    return (int) all.stream().skip(shown.size()).filter(row -> row.rank() == last).count();
  }

  private List<LiveStanding> shownToPlayers(final List<LiveStanding> board) {
    return room.rules().showLeaderboard() ? top(board) : List.of();
  }

  private static LivePlayer playerView(final RoomPlayer player) {
    return new LivePlayer(player.studentId.toString(), player.name, true, player.standing.points());
  }

  private void sendSnapshot(final LiveLink link) {
    final LiveRole role = link.role();
    final RoomPlayer player = role == LiveRole.PLAYER ? players.get(link.personId()) : null;
    final LiveChallengePhase phase = room.phase();
    final boolean answering =
        phase == LiveChallengePhase.OPEN || phase == LiveChallengePhase.CLOSING;
    final Map<Long, Integer> ranks = ranks();
    final LiveQuestionClosedMessage closedNow =
        revealed == null ? null : withYou(closedMessage(role), player, ranks);
    send(
        link,
        LiveServerMessageType.ROOM_SNAPSHOT,
        new LiveSnapshotMessage(
            id.toString(),
            role,
            phase,
            room.position(),
            room.questionCount(),
            LiveChallengeMapper.toSettings(room.rules()),
            now(),
            lobby(role),
            player == null ? null : playerView(player),
            player == null ? null : ranks.get(player.studentId),
            phase == LiveChallengePhase.PREPARE ? prepareMessage() : null,
            answering || phase == LiveChallengePhase.REVEAL ? openMessage() : null,
            player == null ? null : answered.get(player.studentId),
            role == LiveRole.HOST && answering ? progress() : null,
            closedNow,
            room.paused(),
            nextAt));
  }

  private LiveQuestionClosedMessage withYou(
      final LiveQuestionClosedMessage message,
      final RoomPlayer player,
      final Map<Long, Integer> ranks) {
    if (player == null) {
      return message;
    }
    return new LiveQuestionClosedMessage(
        message.position(),
        message.voided(),
        message.last(),
        message.correctChoices(),
        message.explanation(),
        message.optionCounts(),
        message.answeredCount(),
        message.playerCount(),
        message.leaderboard(),
        message.moreAtLastRank(),
        ownResult(player, ranks),
        message.pictures(),
        message.nextPictures(),
        message.paused(),
        message.nextAt());
  }

  private void broadcast(final LiveServerMessageType type, final Object message) {
    final String data = deps.codec().write(message);
    hosts.forEach(link -> link.send(type, data));
    forEachPlayer((player, link) -> link.send(type, data));
  }

  private void forEachPlayer(final BiConsumer<RoomPlayer, LiveLink> action) {
    players.values().stream()
        .filter(player -> player.link != null)
        .forEach(player -> action.accept(player, player.link));
  }

  private void send(final LiveLink link, final LiveServerMessageType type, final Object message) {
    link.send(type, deps.codec().write(message));
  }

  private void moveTo(final LiveChallengePhase phase, final int position) {
    room = room.toBuilder().phase(phase).position(position).build();
  }

  private QuestionBody body() {
    return bodies.get(room.position());
  }

  private Instant now() {
    return deps.clock().instant();
  }

  private RequestContext system() {
    return RequestContext.system(COMPONENT, deps.clock());
  }

  private RequestContext teacher() {
    return system().withActor(Actor.user(room.ownerId().toString(), Set.of(), Set.of()));
  }

  private record Revealed(
      QuestionBody body,
      boolean voided,
      List<LiveOptionCount> counts,
      int answeredCount,
      Map<Long, LiveSubmission> own) {}
}
