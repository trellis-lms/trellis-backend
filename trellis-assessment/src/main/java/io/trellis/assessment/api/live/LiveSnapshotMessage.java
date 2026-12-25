package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.dto.LiveRole;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * {@code room.snapshot}: the first message of every connection, complete on its own. {@code
 * prepare}, {@code question} and {@code closed} are filled by the phase; {@code answered} is what
 * the player already sent.
 */
public record LiveSnapshotMessage(
    @NotNull String challengeId,
    @NotNull LiveRole role,
    @NotNull LiveChallengePhase phase,
    @NotNull int position,
    @NotNull int questionCount,
    @NotNull LiveSettings settings,
    @NotNull Instant serverTime,
    @NotNull LiveLobbyMessage lobby,
    LivePlayer you,
    Integer rank,
    LiveQuestionPrepareMessage prepare,
    LiveQuestionOpenMessage question,
    List<String> answered,
    LiveProgressMessage progress,
    LiveQuestionClosedMessage closed,
    @NotNull boolean paused,
    Instant nextAt) {}
