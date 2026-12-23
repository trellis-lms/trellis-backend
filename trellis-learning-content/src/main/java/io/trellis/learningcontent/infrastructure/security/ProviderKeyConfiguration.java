package io.trellis.learningcontent.infrastructure.security;

import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.platform.security.crypto.AesGcmKeyRing;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The provider key ring. No default: a deployment without keys does not start. */
@Configuration(proxyBeanMethods = false)
public class ProviderKeyConfiguration {

  @Value("${trellis.video.caption-sources.active-key-id}")
  private String activeKeyId;

  @Value("${trellis.video.caption-sources.encryption-keys}")
  private List<String> encryptionKeys;

  @Bean
  ProviderKeyCipher providerKeyCipher() {
    return new AesGcmProviderKeyCipher(AesGcmKeyRing.parse(activeKeyId, encryptionKeys));
  }
}
