package io.trellis.learningcontent.domain.wordmeaning.model;

import java.util.List;

/**
 * One part of speech of one spelling in Wiktionary.
 *
 * @param glosses the English meanings; none for a page that only points elsewhere
 * @param lemmas the words this one is a form or another spelling of
 * @param pronunciation in the language's own notation, else empty
 * @param reading the kana of a Japanese word, else empty
 */
public record DictionaryEntry(
    String word,
    String partOfSpeech,
    List<String> glosses,
    List<String> lemmas,
    String pronunciation,
    String reading) {}
