package io.trellis.learningcontent.domain.videolesson.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.trellis.learningcontent.domain.videolesson.value.RetentionBucket;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ClassCardRulesTest {

  @Test
  void theBucketsStartAtSeventyAndEightyFivePercent() {
    assertEquals(RetentionBucket.LOW, bucketOf("0.699999"));
    assertEquals(RetentionBucket.FAIR, bucketOf("0.700000"));
    assertEquals(RetentionBucket.FAIR, bucketOf("0.849999"));
    assertEquals(RetentionBucket.GOOD, bucketOf("0.850000"));
  }

  @Test
  void twoReviewersGiveNoBucket() {
    assertNull(ClassCardRules.retentionOf(BigDecimal.ONE, 2));
  }

  private static RetentionBucket bucketOf(final String average) {
    return ClassCardRules.retentionOf(new BigDecimal(average), 3);
  }
}
