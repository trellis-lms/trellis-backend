package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * {@code question.closed}: the first message that holds the key of a question. {@code playerCount}
 * is the seats taken now, late joiners included.
 */
public record LiveQuestionClosedMessage(
    @NotNull int position,
    @NotNull boolean voided,
    @NotNull boolean last,
    @NotNull List<String> correctChoices,
    String explanation,
    @NotNull List<LiveOptionCount> optionCounts,
    @NotNull int answeredCount,
    @NotNull int playerCount,
    @NotNull List<LiveStanding> leaderboard,
    @NotNull int moreAtLastRank,
    LiveOwnResult you,
    @NotNull List<LivePicture> pictures,
    @NotNull List<LivePicture> nextPictures,
    @NotNull boolean paused,
    Instant nextAt) {}
