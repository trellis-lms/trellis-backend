package io.trellis.platform.media;

import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicy;
import io.trellis.platform.media.api.MediaRateLimitPolicies;
import io.trellis.platform.media.application.MediaProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

/**
 * Stored pictures (ADR 0021): rows, references, the upload check and the clean-up. The bytes live
 * behind the {@code ObjectStorage} port, which the deployable implements.
 */
@AutoConfiguration
@Import(MediaProperties.class)
@ComponentScan(
    basePackages = {
      "io.trellis.platform.media.application",
      "io.trellis.platform.media.infrastructure"
    })
public class MediaAutoConfiguration {

  @Value("${trellis.rate-limit.policies.media-upload:20/PT1M}")
  private String upload;

  @Bean
  RateLimitPolicy mediaUploadPolicy() {
    return RateLimitPolicies.parse(MediaRateLimitPolicies.UPLOAD, "actor", value -> value, upload);
  }
}
