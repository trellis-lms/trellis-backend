package io.trellis.app.storage;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/**
 * S3-compatible object storage: MinIO locally, Cloudflare R2 in production (region {@code auto}).
 * Credentials come only from the environment ({@code TRELLIS_S3_*}).
 *
 * <p>endpoint: the origin the backend calls ({@code TRELLIS_S3_ENDPOINT}). publicEndpoint: the
 * origin browsers reach, used in presigned links; blank means the same as endpoint ({@code
 * TRELLIS_S3_PUBLIC_ENDPOINT}). region: signing region. bucket: bucket name. accessKey / secretKey:
 * credentials; the secret is sensitive. corsOrigins: the app origins whose pages may PUT and GET
 * through presigned links, written into the bucket's CORS rules by setup.
 */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class S3Properties {
  @Value("${trellis.storage.s3.endpoint:}")
  private String endpoint;

  @Value("${trellis.storage.s3.public-endpoint:}")
  private String publicEndpoint;

  @Value("${trellis.storage.s3.region:us-east-1}")
  private String region;

  @Value("${trellis.storage.s3.bucket:}")
  private String bucket;

  @Value("${trellis.storage.s3.access-key:}")
  private String accessKey;

  @Value("${trellis.storage.s3.secret-key:}")
  private String secretKey;

  @Value("${trellis.storage.s3.cors-origins:}")
  private List<String> corsOrigins;

  /** The origin for links a browser follows. */
  public String browserEndpoint() {
    return publicEndpoint == null || publicEndpoint.isBlank() ? endpoint : publicEndpoint;
  }

  public boolean isConfigured() {
    return endpoint != null
        && !endpoint.isBlank()
        && bucket != null
        && !bucket.isBlank()
        && accessKey != null
        && !accessKey.isBlank()
        && secretKey != null
        && !secretKey.isBlank();
  }
}
