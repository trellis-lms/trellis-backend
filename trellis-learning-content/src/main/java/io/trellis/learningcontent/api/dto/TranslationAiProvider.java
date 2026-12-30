package io.trellis.learningcontent.api.dto;

/**
 * The AI services the translation worker can translate with. The default model is the small, cheap
 * one of each; an administrator may name another.
 */
public enum TranslationAiProvider {
  GEMINI("gemini-3.5-flash-lite"),
  ANTHROPIC("claude-haiku-5-5"),
  OPENAI("gpt-6-luna");

  private final String defaultModel;

  TranslationAiProvider(final String defaultModel) {
    this.defaultModel = defaultModel;
  }

  public String defaultModel() {
    return defaultModel;
  }
}
