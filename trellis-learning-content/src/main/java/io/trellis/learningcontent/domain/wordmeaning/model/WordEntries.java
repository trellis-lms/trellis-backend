package io.trellis.learningcontent.domain.wordmeaning.model;

import java.util.List;

/**
 * What the dictionary has for a tapped word.
 *
 * @param spelled the entries of the word as it is written
 * @param senses the meanings to choose from, those of its dictionary form included
 * @param complete false when a page could not be had in time or at all, which is not the same as
 *     the dictionary lacking the word
 */
public record WordEntries(List<DictionaryEntry> spelled, List<Sense> senses, boolean complete) {
  public static final WordEntries NONE = new WordEntries(List.of(), List.of(), true);
}
