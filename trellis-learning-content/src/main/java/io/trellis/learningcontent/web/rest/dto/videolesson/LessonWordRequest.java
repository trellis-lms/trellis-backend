package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import jakarta.validation.constraints.NotNull;

public record LessonWordRequest(
    @NotNull String id, @NotNull String word, @NotNull String meaning, @NotNull Integer cueIndex) {
  LessonWord toWord() {
    return new LessonWord(id, word, meaning, cueIndex);
  }
}
