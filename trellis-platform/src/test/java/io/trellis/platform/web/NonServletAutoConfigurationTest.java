package io.trellis.platform.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.trellis.platform.web.graphql.GraphQlPlatformAutoConfiguration;
import io.trellis.platform.web.security.WebSecurityAutoConfiguration;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

class NonServletAutoConfigurationTest {
  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void setupAndConsumerContextsDoNotInstantiateTheHttpEdge(final boolean setupEnabled) {
    // Given
    val context =
        new ApplicationContextRunner()
            .withConfiguration(
                AutoConfigurations.of(
                    WebAutoConfiguration.class,
                    WebSecurityAutoConfiguration.class,
                    GraphQlPlatformAutoConfiguration.class))
            .withPropertyValues("trellis.setup.enabled=" + setupEnabled);

    // When
    context.run(
        application -> {
          // Then
          assertThat(application).hasNotFailed();
          assertThat(application).doesNotHaveBean(WebAutoConfiguration.class);
          assertThat(application).doesNotHaveBean(WebSecurityAutoConfiguration.class);
          assertThat(application).doesNotHaveBean(FilterRegistrationBean.class);
          assertThat(application).doesNotHaveBean(SecurityFilterChain.class);
          assertThat(application).doesNotHaveBean(WebMvcConfigurer.class);
          assertThat(application).doesNotHaveBean(WebGraphQlInterceptor.class);
        });
  }
}
