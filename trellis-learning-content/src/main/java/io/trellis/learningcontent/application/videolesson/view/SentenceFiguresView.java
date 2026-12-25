package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param dictationAverage mean of the best scores, null before anybody wrote the sentence
 */
public record SentenceFiguresView(
    @NotNull int cueIndex,
    @NotNull int practised,
    @NotNull int hard,
    @NotNull int weak,
    Double dictationAverage) {}
