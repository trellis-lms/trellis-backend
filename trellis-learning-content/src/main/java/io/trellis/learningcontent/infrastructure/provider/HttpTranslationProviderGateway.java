package io.trellis.learningcontent.infrastructure.provider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.application.video.port.TranslationProviderGateway;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks a provider for a few tokens to learn whether a key and model work. Only the three fixed
 * hosts are called, redirects are not followed, and the provider's answer is reduced to an outcome:
 * none of its words leave this class.
 */
@Component
class HttpTranslationProviderGateway implements TranslationProviderGateway {
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration CALL_TIMEOUT = Duration.ofSeconds(20);
  // Enough for a model that thinks before it answers; the answer itself is not read.
  private static final int TEST_OUTPUT_TOKENS = 64;
  private static final String PROMPT = "Reply with the word OK.";
  private static final String GEMINI_HOST = "https://generativelanguage.googleapis.com";
  private static final String ANTHROPIC_HOST = "https://api.anthropic.com";
  private static final String OPENAI_HOST = "https://api.openai.com";
  private static final String ANTHROPIC_VERSION = "2023-06-01";
  private static final String ROLE = "role";
  private static final String USER = "user";
  private static final String CONTENT = "content";
  private static final String MODEL = "model";
  private static final String MESSAGES = "messages";

  private final JsonMapper json;
  private final String testUrl;
  private final HttpClient http =
      HttpClient.newBuilder()
          .connectTimeout(CONNECT_TIMEOUT)
          .followRedirects(HttpClient.Redirect.NEVER)
          .build();

  /**
   * @param testUrl a fake provider on this machine, for tests only; empty calls the real hosts, and
   *     production refuses to start with it set
   */
  HttpTranslationProviderGateway(
      final JsonMapper json,
      @Value("${trellis.video.translation-providers.test-url:}") final String testUrl) {
    this.json = json;
    this.testUrl = testUrl;
  }

  @Override
  public TranslationProviderTestOutcome test(
      final TranslationAiProvider provider, final String model, final String key) {
    try {
      final HttpResponse<String> response =
          http.send(request(provider, model, key), HttpResponse.BodyHandlers.ofString());
      return outcomeOf(response.statusCode(), response.body());
    } catch (final IOException e) {
      return TranslationProviderTestOutcome.UNREACHABLE;
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return TranslationProviderTestOutcome.UNREACHABLE;
    }
  }

  private HttpRequest request(
      final TranslationAiProvider provider, final String model, final String key) {
    final List<Map<String, String>> messages = List.of(Map.of(ROLE, USER, CONTENT, PROMPT));
    return switch (provider) {
      case GEMINI ->
          post(
              GEMINI_HOST,
              "/v1/models/" + model + ":generateContent",
              Map.of(
                  "contents",
                  List.of(Map.of(ROLE, USER, "parts", List.of(Map.of("text", PROMPT)))),
                  "generationConfig",
                  Map.of("maxOutputTokens", TEST_OUTPUT_TOKENS)),
              Map.of("x-goog-api-key", key));
      case ANTHROPIC ->
          post(
              ANTHROPIC_HOST,
              "/v1/messages",
              Map.of(MODEL, model, "max_tokens", TEST_OUTPUT_TOKENS, MESSAGES, messages),
              Map.of("x-api-key", key, "anthropic-version", ANTHROPIC_VERSION));
      case OPENAI ->
          post(
              OPENAI_HOST,
              "/v1/chat/completions",
              Map.of(MODEL, model, "max_completion_tokens", TEST_OUTPUT_TOKENS, MESSAGES, messages),
              Map.of("Authorization", "Bearer " + key));
    };
  }

  private HttpRequest post(
      final String host,
      final String path,
      final Map<String, Object> body,
      final Map<String, String> headers) {
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create((testUrl.isBlank() ? host : testUrl) + path))
            .timeout(CALL_TIMEOUT)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
    headers.forEach(request::header);
    return request.build();
  }

  private static TranslationProviderTestOutcome outcomeOf(final int status, final String body) {
    if (status >= 200 && status < 300) {
      return TranslationProviderTestOutcome.OK;
    }
    // Gemini answers 400 to a key it does not know, Anthropic to an empty credit balance.
    if (status == 401 || status == 403 || body.contains("API_KEY_INVALID")) {
      return TranslationProviderTestOutcome.KEY_REFUSED;
    }
    if (status == 402
        || status == 429
        || body.contains("credit balance is too low")
        || body.contains("insufficient_quota")) {
      return TranslationProviderTestOutcome.QUOTA_EXHAUSTED;
    }
    if (status == 404 || body.contains("model_not_found")) {
      return TranslationProviderTestOutcome.MODEL_UNKNOWN;
    }
    if (status >= 500) {
      return TranslationProviderTestOutcome.UNREACHABLE;
    }
    return TranslationProviderTestOutcome.FAILED;
  }
}
