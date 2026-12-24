package io.trellis.app.config;

import io.trellis.app.storage.S3ObjectStorage;
import io.trellis.app.storage.S3Properties;
import io.trellis.platform.media.application.port.ObjectStorage;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The bucket behind stored pictures (ADR 0021): S3-compatible, MinIO locally and R2 in production.
 */
@Configuration(proxyBeanMethods = false)
public class StorageConfiguration {

  @Value("${trellis.storage.s3.connect-timeout:5s}")
  private Duration connectTimeout;

  @Value("${trellis.storage.s3.request-timeout:30s}")
  private Duration requestTimeout;

  @Bean
  ObjectStorage objectStorage(final S3Properties s3) {
    return new S3ObjectStorage(
        s3, HttpClient.newBuilder().connectTimeout(connectTimeout).build(), requestTimeout);
  }
}
