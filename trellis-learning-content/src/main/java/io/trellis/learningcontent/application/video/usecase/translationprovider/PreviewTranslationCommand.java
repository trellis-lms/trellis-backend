package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import java.util.List;

/** A few lines an administrator pastes to judge a provider; {@code model} may be null. */
public record PreviewTranslationCommand(
    TranslationAiProvider provider,
    String model,
    String sourceLanguage,
    String targetLanguage,
    String text) {

  /** The lines with something on them. */
  public List<String> lines() {
    return text == null
        ? List.of()
        : text.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
  }
}
