package io.trellis.app.setup;

import io.trellis.app.storage.S3ObjectStorage;
import io.trellis.app.storage.S3Properties;
import io.trellis.platform.media.application.port.ObjectStorage;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import lombok.val;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/**
 * Real MinIO for the picture tests, so the hand-written signing, the presigned uploads and the
 * bucket rules meet a real S3 server. One server serves the test JVM; each context gets a bucket of
 * its own, created the way setup creates it.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MinioTestcontainer {
  private static final String IMAGE =
      "pgsty/minio:RELEASE.2026-08-04T00-00-00Z@sha256:b6bfe7239bfc83fb90d31612d9704d86039dd714f7904b3f1ad68f211e602372";
  private static final int PORT = 9000;
  private static final String USER = "trellis-test";
  private static final String PASSWORD = "trellis-test-secret";
  private static final String REGION = "us-east-1";

  /** Bucket rules setup would write; the CORS origin is the one the browser tests would use. */
  public static final String APP_ORIGIN = "http://localhost:13000";

  /**
   * Built here rather than by overriding {@code S3Properties}: that class is filled by field
   * {@code @Value} injection, which would overwrite a bean's constructor values.
   */
  @Bean
  @Primary
  ObjectStorage minioObjectStorage() throws Exception {
    val endpoint =
        "http://" + Server.INSTANCE.getHost() + ":" + Server.INSTANCE.getMappedPort(PORT);
    val bucket = "test-" + Long.toHexString(System.nanoTime());
    val s3 = new S3Properties(endpoint, "", REGION, bucket, USER, PASSWORD, List.of(APP_ORIGIN));
    val creator =
        new S3BucketCreator(HttpClient.newHttpClient(), Clock.systemUTC(), Duration.ofSeconds(10));
    creator.createBucket(s3);
    creator.configureBucket(s3);
    return new S3ObjectStorage(s3, HttpClient.newHttpClient(), Duration.ofSeconds(10));
  }

  /** Started on first use and left to Testcontainers to remove when the JVM ends. */
  private static final class Server {
    private static final GenericContainer<?> INSTANCE = start();

    private static GenericContainer<?> start() {
      val server =
          new GenericContainer<>(IMAGE)
              .withCommand("server", "/data")
              .withEnv("MINIO_ROOT_USER", USER)
              .withEnv("MINIO_ROOT_PASSWORD", PASSWORD)
              .withExposedPorts(PORT)
              .waitingFor(Wait.forHttp("/minio/health/live").forPort(PORT));
      server.start();
      return server;
    }
  }
}
