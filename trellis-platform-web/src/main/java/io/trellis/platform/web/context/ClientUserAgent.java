package io.trellis.platform.web.context;

/**
 * The client's {@code User-Agent} header, or null when absent. Declared as a controller parameter
 * instead of {@code @RequestHeader} so the header stays out of the OpenAPI contract and generated
 * clients: browsers set it themselves and callers never choose it.
 */
public record ClientUserAgent(String value) {}
