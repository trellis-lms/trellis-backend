package io.trellis.platform.web;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.Actor;
import io.trellis.common.context.TraceContextAccessor;
import io.trellis.platform.aspect.feature.FeatureFlagSource;
import io.trellis.platform.security.ActorResolver;
import io.trellis.platform.security.authz.PreviewLensResolver;
import io.trellis.platform.web.context.ClientUserAgentArgumentResolver;
import io.trellis.platform.web.context.RequestContextArgumentResolver;
import io.trellis.platform.web.context.RequestContextFactory;
import io.trellis.platform.web.error.FrameworkProblemMapper;
import io.trellis.platform.web.error.GlobalExceptionHandler;
import io.trellis.platform.web.error.ProblemErrorController;
import io.trellis.platform.web.error.ProblemFactory;
import io.trellis.platform.web.error.ProblemMapper;
import io.trellis.platform.web.error.ProblemResponseWriter;
import io.trellis.platform.web.error.TrellisProblemMapper;
import io.trellis.platform.web.feature.FeatureSwitchInterceptor;
import io.trellis.platform.web.filter.AmbientRequestContextFilter;
import io.trellis.platform.web.filter.ConcurrencyLimitFilter;
import io.trellis.platform.web.filter.CorrelationIdFilter;
import io.trellis.platform.web.filter.RequestBodyLimitFilter;
import io.trellis.platform.web.filter.RequestLoggingFilter;
import io.trellis.platform.web.json.NulRefusingModule;
import io.trellis.platform.web.path.LoggablePath;
import io.trellis.platform.web.path.RouteTemplates;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.http.converter.autoconfigure.ServerHttpMessageConvertersCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.error.ErrorMvcAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.observation.ServerRequestObservationConvention;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.json.JsonMapper;

/**
 * HTTP edge wiring. Mappers are ordered: platform types first, framework types last. Runs after the
 * platform's security auto-configuration so its {@code ActorResolver} replaces the anonymous
 * default below.
 */
@AutoConfiguration(
    after = io.trellis.platform.security.SecurityAutoConfiguration.class,
    before = ErrorMvcAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(WebProperties.class)
public class WebAutoConfiguration {
  /** Mapper order slots; other modules pick values between them. */
  public static final int TRELLIS_MAPPER_ORDER = Ordered.HIGHEST_PRECEDENCE + 100;

  public static final int FRAMEWORK_MAPPER_ORDER = Ordered.LOWEST_PRECEDENCE - 100;

  private static final List<MediaType> REFUSED_DOCUMENT_TYPES =
      List.of(
          MediaType.APPLICATION_YAML,
          MediaType.APPLICATION_XML,
          MediaType.TEXT_XML,
          MediaType.APPLICATION_CBOR,
          new MediaType("application", "x-jackson-smile"));

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  @Order(TRELLIS_MAPPER_ORDER)
  TrellisProblemMapper trellisProblemMapper() {
    return new TrellisProblemMapper();
  }

  @Bean
  @Order(FRAMEWORK_MAPPER_ORDER)
  FrameworkProblemMapper frameworkProblemMapper() {
    return new FrameworkProblemMapper();
  }

  /** Reads the route table at the first request, when every mapping is registered. */
  @Bean
  LoggablePath loggablePath(
      final ObjectProvider<RequestMappingHandlerMapping> mappings,
      final ObjectProvider<RouteTemplates> others) {
    return new LoggablePath(
        () ->
            Stream.concat(
                    mappings.stream()
                        .flatMap(mapping -> mapping.getHandlerMethods().keySet().stream())
                        .map(RequestMappingInfo::getPatternValues)
                        .flatMap(Collection::stream),
                    others.stream().map(RouteTemplates::templates).flatMap(Collection::stream))
                .toList());
  }

  /** The server span records the request URL, so it gets the same masked path as the log. */
  @Bean
  ServerRequestObservationConvention serverRequestObservationConvention(final LoggablePath paths) {
    return new MaskedPathObservationConvention(paths);
  }

  @Bean
  ProblemFactory problemFactory(
      final List<ProblemMapper> mappers,
      final ObjectProvider<TraceContextAccessor> trace,
      final LoggablePath paths) {
    return new ProblemFactory(
        mappers, trace.getIfAvailable(() -> TraceContextAccessor.NOOP), paths);
  }

  @Bean
  GlobalExceptionHandler globalExceptionHandler(ProblemFactory problems) {
    return new GlobalExceptionHandler(problems);
  }

  @Bean
  ProblemErrorController problemErrorController(ProblemFactory problems) {
    return new ProblemErrorController(problems);
  }

  @Bean
  ProblemResponseWriter problemResponseWriter(ProblemFactory problems, JsonMapper json) {
    return new ProblemResponseWriter(problems, json);
  }

  // Runs after Boot's own JSON customizer, so this converter takes the single JSON slot. The API is
  // JSON only: Spring registers the other formats whenever their libraries are on the classpath,
  // and the converters builder can replace those but not switch them off.
  @Bean
  @Order(Ordered.LOWEST_PRECEDENCE)
  ServerHttpMessageConvertersCustomizer jsonOnlyConverterCustomizer(final JsonMapper json) {
    final JsonMapper requestJson = json.rebuild().addModule(NulRefusingModule.create()).build();

    return builder ->
        builder
            .withJsonConverter(new JacksonJsonHttpMessageConverter(requestJson))
            .configureMessageConvertersList(
                converters -> converters.removeIf(WebAutoConfiguration::isOtherDocumentFormat));
  }

  private static boolean isOtherDocumentFormat(final HttpMessageConverter<?> converter) {
    return converter.getSupportedMediaTypes().stream()
        .anyMatch(
            supported -> REFUSED_DOCUMENT_TYPES.stream().anyMatch(supported::equalsTypeAndSubtype));
  }

  @Bean
  @ConditionalOnMissingBean
  ActorResolver anonymousActorResolver() {
    return Actor::anonymous;
  }

  @Bean
  RequestContextFactory requestContextFactory(
      ActorResolver actors,
      ObjectProvider<TraceContextAccessor> trace,
      Clock clock,
      ObjectProvider<PreviewLensResolver> lenses) {
    return new RequestContextFactory(
        actors,
        trace.getIfAvailable(() -> TraceContextAccessor.NOOP),
        clock,
        lenses::getIfAvailable);
  }

  @Bean
  WebMvcConfigurer requestContextArgumentResolverConfigurer(RequestContextFactory factory) {
    return new WebMvcConfigurer() {
      @Override
      public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new RequestContextArgumentResolver(factory));
      }
    };
  }

  @Bean
  WebMvcConfigurer featureSwitchConfigurer(final ObjectProvider<FeatureFlagSource> flags) {
    return new WebMvcConfigurer() {
      @Override
      public void addInterceptors(final InterceptorRegistry registry) {
        registry.addInterceptor(new FeatureSwitchInterceptor(flags));
      }
    };
  }

  @Bean
  WebMvcConfigurer clientUserAgentArgumentResolverConfigurer() {
    return new WebMvcConfigurer() {
      @Override
      public void addArgumentResolvers(final List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new ClientUserAgentArgumentResolver());
      }
    };
  }

  @Bean
  FilterRegistrationBean<CorrelationIdFilter> correlationIdFilter(
      WebProperties properties, Clock clock) {
    var registration =
        new FilterRegistrationBean<>(
            new CorrelationIdFilter(Pattern.compile(properties.correlationIdPattern()), clock));
    registration.setOrder(WebFilterOrder.CORRELATION_ID);
    return registration;
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "trellis.web",
      name = "request-log",
      havingValue = "true",
      matchIfMissing = true)
  FilterRegistrationBean<RequestLoggingFilter> requestLoggingFilter(final LoggablePath paths) {
    var registration = new FilterRegistrationBean<>(new RequestLoggingFilter(paths));
    registration.setOrder(WebFilterOrder.REQUEST_LOG);
    return registration;
  }

  @Bean
  FilterRegistrationBean<ConcurrencyLimitFilter> concurrencyLimitFilter(
      final WebProperties properties,
      final ProblemResponseWriter problems,
      final MeterRegistry meters,
      final Clock clock) {
    final FilterRegistrationBean<ConcurrencyLimitFilter> registration =
        new FilterRegistrationBean<>(
            new ConcurrencyLimitFilter(
                properties.maxInFlight(), properties.retryAfter(), problems, meters, clock));
    registration.setOrder(WebFilterOrder.CONCURRENCY_LIMIT);
    return registration;
  }

  @Bean
  FilterRegistrationBean<RequestBodyLimitFilter> requestBodyLimitFilter(
      final WebProperties properties, final ProblemResponseWriter problems) {
    final FilterRegistrationBean<RequestBodyLimitFilter> registration =
        new FilterRegistrationBean<>(
            new RequestBodyLimitFilter(
                properties.requestBodyMaxSize(),
                properties.requestBodyLargeMaxSize(),
                properties.requestBodyLargePaths(),
                problems));
    registration.setOrder(WebFilterOrder.REQUEST_BODY_LIMIT);
    return registration;
  }

  @Bean
  FilterRegistrationBean<AmbientRequestContextFilter> ambientRequestContextFilter(
      final RequestContextFactory factory,
      final ProblemResponseWriter problems,
      final MeterRegistry meters) {
    final FilterRegistrationBean<AmbientRequestContextFilter> registration =
        new FilterRegistrationBean<>(new AmbientRequestContextFilter(factory, problems, meters));
    registration.setOrder(WebFilterOrder.REQUEST_CONTEXT);
    return registration;
  }
}
