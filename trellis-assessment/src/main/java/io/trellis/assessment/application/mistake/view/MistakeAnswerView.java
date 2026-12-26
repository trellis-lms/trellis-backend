package io.trellis.assessment.application.mistake.view;

import java.util.List;

/** An answer the student gave: chosen option ids, or typed text. */
public record MistakeAnswerView(List<String> optionIds, String text) {}
