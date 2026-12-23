package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.application.question.port.AnswerKeyCipher;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The answer key ring. No default: a deployment without keys does not start. */
@Configuration(proxyBeanMethods = false)
public class AnswerKeyConfiguration {

  @Value("${trellis.assessment.answer-key.active-id}")
  private String activeId;

  @Value("${trellis.assessment.answer-key.keys}")
  private List<String> keys;

  @Bean
  AnswerKeyCipher answerKeyCipher() {
    return new AesGcmAnswerKeyCipher(activeId, keys);
  }
}
