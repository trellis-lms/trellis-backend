package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import graphql.ExecutionInput;
import graphql.GraphQL;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.aspect.ratelimit.LocalRateLimiterStore;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.aspect.ratelimit.RateLimitPolicies;
import io.trellis.platform.web.graphql.GraphQlContextKeys;
import io.trellis.platform.web.graphql.GraphQlCostInstrumentation;
import io.trellis.platform.web.security.HttpRateLimitConfiguration;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.val;
import org.junit.jupiter.api.Test;

/** TL-170 D3: an operation is charged its computed complexity, not one token. */
class GraphQlCostQuotaTest {
  private static final String CHEAP = "{ a }";
  private static final String EXPENSIVE = "{ a b c d e f g h }";
  private static final String BUDGET = "10/PT1H";

  @Test
  void expensiveOperationConsumesMoreTokensThanACheapOne() {
    // Given
    val cheapCaller = graphQl();
    val expensiveCaller = graphQl();

    // When
    val cheapRuns = runsUntilRefused(cheapCaller, CHEAP, "cheap");
    val expensiveRuns = runsUntilRefused(expensiveCaller, EXPENSIVE, "expensive");

    // Then
    assertEquals(10, cheapRuns);
    assertEquals(1, expensiveRuns);
    assertTrue(cheapRuns > expensiveRuns);
  }

  @Test
  void refusalCarriesTheRateLimitedCodeAndTheRetryAfterForTheHttpLayer() {
    // Given
    val graphQl = graphQl();
    val context = Map.<String, Object>of(GraphQlContextKeys.REQUEST_CONTEXT, context("alice"));
    graphQl.execute(input(EXPENSIVE, context));
    val refusedInput = input(EXPENSIVE, context);

    // When
    val refused = graphQl.execute(refusedInput);

    // Then
    assertEquals(
        "RATE_LIMITED", refused.getErrors().getFirst().getExtensions().get("code").toString());
    assertTrue(
        (Long) refusedInput.getGraphQLContext().get(GraphQlContextKeys.RETRY_AFTER_SECONDS) >= 1);
  }

  private static int runsUntilRefused(
      final GraphQL graphQl, final String query, final String caller) {
    val context = Map.<String, Object>of(GraphQlContextKeys.REQUEST_CONTEXT, context(caller));
    int runs = 0;
    while (graphQl.execute(input(query, context)).getErrors().isEmpty()) {
      runs++;
    }
    return runs;
  }

  private static ExecutionInput input(final String query, final Map<String, Object> context) {
    return ExecutionInput.newExecutionInput().query(query).graphQLContext(context).build();
  }

  private static RequestContext context(final String user) {
    return RequestContext.builder()
        .actor(Actor.user(user, Set.of(), Set.of()))
        .correlationId("test-correlation-id")
        .locale(Locale.ROOT)
        .requestTime(Instant.EPOCH)
        .build();
  }

  private static GraphQL graphQl() {
    val engine =
        new RateLimitEngine(
            new LocalRateLimiterStore(100),
            List.of(
                RateLimitPolicies.parse(
                    HttpRateLimitConfiguration.GRAPHQL_COST, "actor", value -> value, BUDGET)),
            RateLimitEngineTest.properties(),
            new SimpleMeterRegistry(),
            Clock.systemUTC());
    val schema =
        new SchemaGenerator()
            .makeExecutableSchema(
                new SchemaParser()
                    .parse(
                        "type Query { a: Int b: Int c: Int d: Int e: Int f: Int g: Int h: Int }"),
                RuntimeWiring.newRuntimeWiring().build());
    return GraphQL.newGraphQL(schema)
        .instrumentation(new GraphQlCostInstrumentation(engine))
        .build();
  }
}
