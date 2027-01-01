package io.trellis.learningcontent.domain.wordmeaning.model;

import io.trellis.learningcontent.api.dto.WordClass;
import io.trellis.learningcontent.domain.wordmeaning.value.PronunciationSource;

/**
 * What a provider said about a word.
 *
 * @param pronunciation in the language's own notation; empty while no answer had a usable one
 * @param reading the kana of a Japanese word, else empty
 * @param dictionaryWord the Wiktionary headword the meaning was chosen from, else empty
 * @param pronunciationSource where {@code pronunciation} came from
 * @param dictionaryMissed made while the dictionary could not be had, so to be made again
 */
public record WordMeaning(
    String meaning,
    WordClass wordClass,
    String explanation,
    String pronunciation,
    String reading,
    String dictionaryWord,
    PronunciationSource pronunciationSource,
    boolean dictionaryMissed) {}
