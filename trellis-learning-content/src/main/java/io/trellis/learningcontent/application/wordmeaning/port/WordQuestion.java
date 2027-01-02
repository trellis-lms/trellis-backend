package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.domain.wordmeaning.model.Sense;
import java.util.List;

/**
 * A word and the line it is in, as the learner sees them, and the languages to answer between.
 *
 * @param senses the dictionary's meanings to choose from; none when it does not have the word
 */
public record WordQuestion(
    String word, String line, String sourceLanguage, String targetLanguage, List<Sense> senses) {}
