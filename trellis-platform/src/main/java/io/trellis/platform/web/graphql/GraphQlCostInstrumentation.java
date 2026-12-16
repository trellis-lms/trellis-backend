package io.trellis.platform.web.graphql;

import graphql.ExecutionResult;
import graphql.GraphQLContext;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.analysis.QueryComplexityCalculator;
import graphql.execution.AbortExecutionException;
import graphql.execution.ExecutionContext;
import graphql.execution.instrumentation.InstrumentationContext;
import graphql.execution.instrumentation.InstrumentationState;
import graphql.execution.instrumentation.SimplePerformantInstrumentation;
import graphql.execution.instrumentation.parameters.InstrumentationExecuteOperationParameters;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.ProblemFields;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import io.trellis.platform.web.security.ActorQuotaFilter;
import io.trellis.platform.web.security.HttpRateLimitConfiguration;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Charges an operation's computed complexity (the same field count {@code
 * MaxQueryComplexityInstrumentation} limits per request) to a per-caller token bucket (TL-170 D3),
 * so many cheap queries and a few huge ones both run out. The caller is the actor, or the client
 * address when anonymous. An exhausted bucket aborts the operation with a {@code RATE_LIMITED}
 * error and a {@code Retry-After} the HTTP interceptor copies to the response. Fails open.
 */
public final class GraphQlCostInstrumentation extends SimplePerformantInstrumentation {
  static final String IP_SUBJECT_PREFIX = "ip:";
  private static final String EXTENSION_RETRY_AFTER = "retryAfterSeconds";
  private static final long MIN_RETRY_AFTER_SECONDS = 1;
  private final RateLimitEngine engine;

  public GraphQlCostInstrumentation(final RateLimitEngine engine) {
    this.engine = engine;
  }

  @Override
  public InstrumentationContext<ExecutionResult> beginExecuteOperation(
      final InstrumentationExecuteOperationParameters parameters,
      final InstrumentationState state) {
    final ExecutionContext execution = parameters.getExecutionContext();
    final GraphQLContext graphQlContext = execution.getGraphQLContext();
    final String subject = subjectOf(graphQlContext);
    if (subject == null) {
      return super.beginExecuteOperation(parameters, state);
    }
    final int cost =
        QueryComplexityCalculator.newCalculator()
            .fieldComplexityCalculator((environment, childComplexity) -> 1 + childComplexity)
            .schema(execution.getGraphQLSchema())
            .document(execution.getDocument())
            .operationName(execution.getExecutionInput().getOperationName())
            .variables(execution.getCoercedVariables())
            .build()
            .calculate();
    final Duration wait =
        engine.consumeFailOpen(HttpRateLimitConfiguration.GRAPHQL_COST, subject, cost);
    if (wait.isZero()) {
      return super.beginExecuteOperation(parameters, state);
    }
    final long seconds = Math.max(MIN_RETRY_AFTER_SECONDS, wait.toSeconds() + 1);
    graphQlContext.put(GraphQlContextKeys.RETRY_AFTER_SECONDS, seconds);
    throw new AbortExecutionException(List.of(rateLimited(graphQlContext, seconds)));
  }

  private static String subjectOf(final GraphQLContext graphQlContext) {
    final RequestContext ctx = graphQlContext.get(GraphQlContextKeys.REQUEST_CONTEXT);
    if (ctx != null) {
      final String actor = ActorQuotaFilter.subjectOf(ctx.actor());
      if (actor != null) return actor;
    }
    final String address = graphQlContext.get(GraphQlContextKeys.CLIENT_ADDRESS);
    return address == null ? null : IP_SUBJECT_PREFIX + address;
  }

  private static GraphQLError rateLimited(final GraphQLContext graphQlContext, final long seconds) {
    final Map<String, Object> extensions = new LinkedHashMap<>();
    extensions.put(
        TrellisGraphQlExceptionResolver.EXTENSION_CODE, GraphQlErrorCode.RATE_LIMITED.name());
    extensions.put(
        TrellisGraphQlExceptionResolver.EXTENSION_ERROR_CODE,
        PlatformErrorCode.RATE_LIMITED.code());
    extensions.put(EXTENSION_RETRY_AFTER, seconds);
    final RequestContext ctx = graphQlContext.get(GraphQlContextKeys.REQUEST_CONTEXT);
    if (ctx != null) {
      extensions.put(ProblemFields.CORRELATION_ID, ctx.correlationId());
    }
    return GraphqlErrorBuilder.newError()
        .errorType(GraphQlErrorCode.RATE_LIMITED)
        .message(PlatformErrorCode.RATE_LIMITED.title())
        .extensions(extensions)
        .build();
  }
}
