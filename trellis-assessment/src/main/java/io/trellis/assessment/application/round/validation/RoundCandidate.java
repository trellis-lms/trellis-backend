package io.trellis.assessment.application.round.validation;

import io.trellis.assessment.domain.round.model.RoundSettings;
import java.math.BigDecimal;

/** Settings to check against the exam revision the round pins. */
public record RoundCandidate(RoundSettings settings, BigDecimal totalPoints) {}
