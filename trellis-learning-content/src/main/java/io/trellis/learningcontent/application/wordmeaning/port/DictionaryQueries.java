package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.domain.wordmeaning.model.DictionaryEntry;
import java.util.List;

/**
 * The dictionary asked about a tapped word while the learner waits. It never fails: a page that is
 * missing, late or refused simply has no entries.
 */
public interface DictionaryQueries {
  /** The lookups of one tap, which share one time budget. */
  Lookup open();

  interface Lookup {
    /**
     * The entries of a word as written, with how they are said. A Simplified Chinese page that only
     * points to its Traditional one answers with that page's entries.
     */
    List<DictionaryEntry> spelled(String language, String word);

    /** The entries of a dictionary form, for their meanings only. */
    List<DictionaryEntry> meanings(String language, String word);

    /** False once a page asked for went unanswered. A page that does not exist is an answer. */
    boolean isComplete();
  }
}
