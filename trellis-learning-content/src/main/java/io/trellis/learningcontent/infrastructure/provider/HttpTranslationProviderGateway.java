package io.trellis.learningcontent.infrastructure.provider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.TranslationPreviewRequest;
import io.trellis.learningcontent.application.video.port.TranslationPreviewResult;
import io.trellis.learningcontent.application.video.port.TranslationProviderGateway;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls a provider for an administrator: a few tokens to learn whether a key and model work, or a
 * few pasted lines to see how it translates. Only the four fixed hosts are called and redirects are
 * not followed. A failed answer is reduced to an outcome: none of its words leave this class.
 */
@Component
class HttpTranslationProviderGateway implements TranslationProviderGateway {
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration CALL_TIMEOUT = Duration.ofSeconds(20);
  // Enough for a model that thinks before it answers; the answer itself is not read.
  private static final int TEST_OUTPUT_TOKENS = 64;
  private static final int PREVIEW_OUTPUT_TOKENS = 2048;
  // A dictionary entry is short; the room is for a model that thinks before it answers.
  private static final int REPLY_OUTPUT_TOKENS = 1024;
  // A learner is looking at a popup while this runs.
  private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(8);
  private static final String PROMPT = "Reply with the word OK.";
  private static final String PREVIEW_PROMPT =
      """
      Translate each numbered line from %s to %s. Answer with one line for each, as "number. \
      translation", and nothing else.

      %s""";
  private static final Pattern NUMBERING = Pattern.compile("^\\d+[.)]\\s*");
  private static final String GOOGLE_HOST = "https://translation.googleapis.com";
  private static final String GOOGLE_PATH = "/language/translate/v2";
  private static final String GOOGLE_KEY_HEADER = "x-goog-api-key";
  // Google answers 403 to a key that is over its rate, not only to one it does not accept.
  private static final List<String> GOOGLE_LIMIT_MARKERS =
      List.of(
          "rateLimitExceeded",
          "userRateLimitExceeded",
          "dailyLimitExceeded",
          "quotaExceeded",
          "RATE_LIMIT_EXCEEDED",
          "BILLING_DISABLED",
          "billingNotEnabled");
  private static final String TEXT = "text";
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
    final HttpRequest request = chat(provider, model, key, PROMPT, TEST_OUTPUT_TOKENS);
    try {
      final HttpResponse<String> response =
          http.send(request, HttpResponse.BodyHandlers.ofString());
      return outcomeOf(provider, response.statusCode(), response.body());
    } catch (final IOException e) {
      return TranslationProviderTestOutcome.UNREACHABLE;
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return TranslationProviderTestOutcome.UNREACHABLE;
    }
  }

  /** What a chat provider answered, and what it counted. */
  record ChatReply(
      TranslationProviderTestOutcome outcome, String text, long inputTokens, long outputTokens) {}

  /** One prompt to a chat provider; never throws for anything the provider or network does. */
  ChatReply reply(
      final TranslationAiProvider provider,
      final String model,
      final String key,
      final String prompt) {
    final HttpRequest request =
        HttpRequest.newBuilder(
                chat(provider, model, key, prompt, REPLY_OUTPUT_TOKENS), (name, value) -> true)
            .timeout(REPLY_TIMEOUT)
            .build();
    try {
      final HttpResponse<String> response =
          http.send(request, HttpResponse.BodyHandlers.ofString());
      final TranslationProviderTestOutcome outcome =
          outcomeOf(provider, response.statusCode(), response.body());
      return outcome == TranslationProviderTestOutcome.OK
          ? chatReply(provider, response.body())
          : new ChatReply(outcome, "", 0, 0);
    } catch (final IOException e) {
      return new ChatReply(TranslationProviderTestOutcome.UNREACHABLE, "", 0, 0);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return new ChatReply(TranslationProviderTestOutcome.UNREACHABLE, "", 0, 0);
    }
  }

  private ChatReply chatReply(final TranslationAiProvider provider, final String body) {
    final JsonNode answer;
    try {
      answer = json.readTree(body);
    } catch (final JacksonException e) {
      return new ChatReply(TranslationProviderTestOutcome.FAILED, "", 0, 0);
    }
    final JsonNode usage =
        answer.path(provider == TranslationAiProvider.GEMINI ? "usageMetadata" : "usage");
    final String[] fields =
        switch (provider) {
          case GEMINI -> new String[] {"promptTokenCount", "candidatesTokenCount"};
          case ANTHROPIC -> new String[] {"input_tokens", "output_tokens"};
          default -> new String[] {"prompt_tokens", "completion_tokens"};
        };
    return new ChatReply(
        TranslationProviderTestOutcome.OK,
        replyText(provider, answer),
        usage.path(fields[0]).asLong(0),
        usage.path(fields[1]).asLong(0));
  }

  private static String replyText(final TranslationAiProvider provider, final JsonNode answer) {
    return switch (provider) {
      case GEMINI -> textOf(answer.path("candidates").path(0).path(CONTENT).path("parts"));
      case ANTHROPIC -> textOf(answer.path(CONTENT));
      default -> answer.path("choices").path(0).path("message").path(CONTENT).asString("");
    };
  }

  @Override
  public TranslationPreviewResult translate(
      final TranslationAiProvider provider,
      final String model,
      final String key,
      final TranslationPreviewRequest preview) {
    final boolean isGoogle = provider == TranslationAiProvider.GOOGLE_TRANSLATE;
    final HttpRequest request =
        isGoogle
            ? google(
                model, key, preview.lines(), preview.sourceLanguage(), preview.targetLanguage())
            : chat(provider, model, key, previewPrompt(preview), PREVIEW_OUTPUT_TOKENS);
    try {
      final HttpResponse<String> response =
          http.send(request, HttpResponse.BodyHandlers.ofString());
      final TranslationProviderTestOutcome outcome =
          outcomeOf(provider, response.statusCode(), response.body());
      if (outcome != TranslationProviderTestOutcome.OK) {
        return failed(outcome, true);
      }
      final List<String> lines = translatedLines(provider, response.body());
      return lines.size() == preview.lines().size()
          ? new TranslationPreviewResult(outcome, lines, true)
          : new TranslationPreviewResult(TranslationProviderTestOutcome.FAILED, List.of(), true);
    } catch (final ConnectException | HttpConnectTimeoutException e) {
      return failed(TranslationProviderTestOutcome.UNREACHABLE, false);
    } catch (final IOException e) {
      return failed(TranslationProviderTestOutcome.UNREACHABLE, true);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return failed(TranslationProviderTestOutcome.UNREACHABLE, true);
    }
  }

  private static TranslationPreviewResult failed(
      final TranslationProviderTestOutcome outcome, final boolean sent) {
    return new TranslationPreviewResult(outcome, List.of(), sent);
  }

  private static String previewPrompt(final TranslationPreviewRequest preview) {
    final StringBuilder numbered = new StringBuilder();
    for (int index = 0; index < preview.lines().size(); index++) {
      numbered.append(index + 1).append(". ").append(preview.lines().get(index)).append('\n');
    }
    return PREVIEW_PROMPT.formatted(
        preview.sourceLanguage(), preview.targetLanguage(), numbered.toString());
  }

  private List<String> translatedLines(final TranslationAiProvider provider, final String body) {
    final JsonNode answer = json.readTree(body);
    if (provider == TranslationAiProvider.GOOGLE_TRANSLATE) {
      return answer
          .path("data")
          .path("translations")
          .valueStream()
          .map(item -> item.path("translatedText").asString())
          .toList();
    }
    return replyText(provider, answer)
        .lines()
        .map(String::strip)
        .filter(line -> !line.isEmpty())
        .map(line -> NUMBERING.matcher(line).replaceFirst(""))
        .toList();
  }

  private static String textOf(final JsonNode parts) {
    return parts
        .valueStream()
        .map(part -> part.path(TEXT).asString(""))
        .collect(Collectors.joining());
  }

  private HttpRequest google(
      final String model,
      final String key,
      final List<String> lines,
      final String source,
      final String target) {
    final Map<String, Object> body = new LinkedHashMap<>();
    body.put("q", lines);
    body.put("target", googleLanguage(target));
    if (source != null) {
      body.put("source", googleLanguage(source));
    }
    body.put("format", TEXT);
    body.put(MODEL, model);
    return post(GOOGLE_HOST, GOOGLE_PATH, body, Map.of(GOOGLE_KEY_HEADER, key));
  }

  // Google names Chinese by region and knows few other regional tags; the worker maps them alike.
  private static String googleLanguage(final String tag) {
    if (tag.equals("zh-TW") || tag.equals("zh-Hant")) {
      return "zh-TW";
    }
    final String base = tag.split("-", 2)[0];
    return base.equals("zh") ? "zh-CN" : base;
  }

  private HttpRequest chat(
      final TranslationAiProvider provider,
      final String model,
      final String key,
      final String prompt,
      final int maxTokens) {
    final List<Map<String, String>> messages = List.of(Map.of(ROLE, USER, CONTENT, prompt));
    return switch (provider) {
      case GEMINI ->
          post(
              GEMINI_HOST,
              "/v1/models/" + model + ":generateContent",
              Map.of(
                  "contents",
                  List.of(Map.of(ROLE, USER, "parts", List.of(Map.of(TEXT, prompt)))),
                  "generationConfig",
                  Map.of("maxOutputTokens", maxTokens)),
              Map.of("x-goog-api-key", key));
      case ANTHROPIC ->
          post(
              ANTHROPIC_HOST,
              "/v1/messages",
              Map.of(MODEL, model, "max_tokens", maxTokens, MESSAGES, messages),
              Map.of("x-api-key", key, "anthropic-version", ANTHROPIC_VERSION));
      case OPENAI ->
          post(
              OPENAI_HOST,
              "/v1/chat/completions",
              Map.of(MODEL, model, "max_completion_tokens", maxTokens, MESSAGES, messages),
              Map.of("Authorization", "Bearer " + key));
      case GOOGLE_TRANSLATE ->
          throw new IllegalStateException(LearningContentMessages.TRANSLATION_NOT_A_CHAT_PROVIDER);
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

  private static TranslationProviderTestOutcome outcomeOf(
      final TranslationAiProvider provider, final int status, final String body) {
    if (status >= 200 && status < 300) {
      return TranslationProviderTestOutcome.OK;
    }
    if (provider == TranslationAiProvider.GOOGLE_TRANSLATE
        && GOOGLE_LIMIT_MARKERS.stream().anyMatch(body::contains)) {
      return TranslationProviderTestOutcome.QUOTA_EXHAUSTED;
    }
    // Gemini answers 400 to a key it does not know, Anthropic to an empty credit balance.
    if (status == 401
        || status == 403
        || body.contains("API_KEY_INVALID")
        || body.contains("API key not valid")) {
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
