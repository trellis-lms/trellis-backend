package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** The same shape a client sends to create or change a round. */
public record RoundSettingsView(
    @NotNull String name,
    @NotNull RoundMode mode,
    @NotNull RoundAudience audience,
    @NotNull List<String> classIds,
    @NotNull List<String> studentIds,
    Instant opensAt,
    Instant closesAt,
    Instant dueAt,
    @NotNull RoundLatePolicy latePolicy,
    Integer durationMinutes,
    Integer maxAttempts,
    boolean shuffleQuestions,
    boolean shuffleOptions,
    boolean requireFullScreen,
    Integer leaveLimit,
    @NotNull RoundReleaseRules release,
    @NotNull BigDecimal threshold,
    boolean hideIncorrectAnswers,
    @NotNull RichDocument instructions,
    @NotNull RichDocument notice,
    String paperHeader,
    @NotNull StatementScoring statementScoring,
    boolean releaseAtHandIn) {}
