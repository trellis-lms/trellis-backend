package io.trellis.learningcontent.application.wordmeaning.usecase;

/**
 * A tapped word, the caption line it is in and the languages to explain it between.
 *
 * @param transcriptId the stored transcript of the line, or null when the captions are not stored
 */
public record LookUpWordMeaningCommand(
    String word, String line, String sourceLanguage, String targetLanguage, String transcriptId) {}
