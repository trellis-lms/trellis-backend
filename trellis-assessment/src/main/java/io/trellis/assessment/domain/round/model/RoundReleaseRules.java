package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RoundRelease;

/** When each part of a result may be released to the student. */
public record RoundReleaseRules(
    RoundRelease score, RoundRelease responses, RoundRelease answers, RoundRelease explanations) {}
