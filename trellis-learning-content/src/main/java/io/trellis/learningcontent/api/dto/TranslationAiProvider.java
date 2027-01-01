package io.trellis.learningcontent.api.dto;

/**
 * The services the translation worker can translate with: AI models, and Google Cloud Translation,
 * which is billed by the character. The default model is the small, cheap one of each; an
 * administrator may name another.
 */
public enum TranslationAiProvider {
  GEMINI("gemini-3.5-flash-lite", false),
  ANTHROPIC("claude-haiku-5-5", false),
  OPENAI("gpt-6-luna", false),
  GOOGLE_TRANSLATE("nmt", true);

  private final String defaultModel;
  private final boolean meteredByCharacter;

  TranslationAiProvider(final String defaultModel, final boolean meteredByCharacter) {
    this.defaultModel = defaultModel;
    this.meteredByCharacter = meteredByCharacter;
  }

  public String defaultModel() {
    return defaultModel;
  }

  /** Billed for every character sent, so a monthly cap is kept on it. */
  public boolean meteredByCharacter() {
    return meteredByCharacter;
  }
}
