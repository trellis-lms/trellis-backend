package io.trellis.learningcontent.domain.videolesson.value;

/**
 * A word the teacher wants the class to learn.
 *
 * @param id chosen by the editor, unique within the lesson and kept from save to save
 * @param cueIndex the sentence the word comes from
 */
public record LessonWord(String id, String word, String meaning, int cueIndex) {
  public LessonWord tidied() {
    return new LessonWord(id, word.strip(), meaning.strip(), cueIndex);
  }
}
