package io.trellis.learningcontent.domain.videolesson.model;

/**
 * How the assigned students did on one key sentence.
 *
 * @param practised students who said or wrote it
 * @param hard students whose latest rating is hard
 * @param weak students who rated it hard or never wrote it well enough
 * @param dictationAverage mean of the best scores, null before anybody wrote it
 */
public record SentenceFigures(
    int cueIndex, int practised, int hard, int weak, Double dictationAverage) {

  public static SentenceFigures none(final int cueIndex) {
    return new SentenceFigures(cueIndex, 0, 0, 0, null);
  }
}
