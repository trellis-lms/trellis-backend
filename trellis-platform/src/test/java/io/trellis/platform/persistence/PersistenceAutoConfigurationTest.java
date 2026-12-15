package io.trellis.platform.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.trellis.platform.persistence.transaction.RetryingTransactions;
import io.trellis.platform.persistence.transaction.TransactionRetryProperties;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.transaction.PlatformTransactionManager;

class PersistenceAutoConfigurationTest {
  @Test
  void renamedRetryPropertiesRetainTheirBeanNameAndConfiguration() {
    // Given
    val context =
        new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PersistenceAutoConfiguration.class))
            .withInitializer(
                application ->
                    application
                        .getBeanFactory()
                        .setConversionService(ApplicationConversionService.getSharedInstance()))
            .withBean(
                PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class))
            .withPropertyValues("trellis.persistence.tx-retry.max-attempts=5");

    // When
    context.run(
        application -> {
          // Then
          assertNull(application.getStartupFailure());
          val properties = application.getBean(TransactionRetryProperties.class);
          assertSame(
              properties,
              application.getBean("io.trellis.platform.persistence.tx.TransactionRetryProperties"));
          assertEquals(5, properties.maxAttempts());
          assertNotNull(application.getBean(RetryingTransactions.class));
        });
  }
}
