package com.aman.APIGateway.filter;

import com.aman.APIGateway.service.JwtService;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Gateway filter that authenticates requests using the JWT issued by user-service.
 * <p>
 * Public endpoints (signup/login) pass through. For everything else a valid
 * {@code Authorization: Bearer <token>} header is required; otherwise 401 is returned.
 * On success the user id is forwarded to downstream services as {@code X-User-Id}.
 * <p>
 * Declare it <em>before</em> {@code StripPrefix} in the route filters so the paths
 * below are matched against the original {@code /api/v1/...} path.
 */
@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationFilter.class);

    static final String USER_ID_HEADER = "X-User-Id";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final List<String> OPEN_ENDPOINTS = List.of(
            "/api/v1/users/auth/**"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final JwtService jwtService;

    public AuthenticationFilter(JwtService jwtService) {
        super(Config.class);
        this.jwtService = jwtService;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // Never trust a client-supplied identity header
            ServerHttpRequest.Builder sanitized = request.mutate().headers(h -> h.remove(USER_ID_HEADER));

            if (isOpenEndpoint(request.getURI().getPath())) {
                return chain.filter(exchange.mutate().request(sanitized.build()).build());
            }

            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
                return unauthorized(exchange, "Missing or malformed Authorization header");
            }

            try {
                Claims claims = jwtService.parseToken(authHeader.substring(BEARER_PREFIX.length()).trim());
                ServerHttpRequest authenticated = sanitized
                        .header(USER_ID_HEADER, claims.getSubject())
                        .build();
                return chain.filter(exchange.mutate().request(authenticated).build());
            } catch (Exception e) {
                // JwtException (bad signature, expired, malformed) or IllegalArgumentException (blank token)
                log.debug("JWT validation failed: {}", e.getMessage());
                return unauthorized(exchange, "Invalid or expired token");
            }
        };
    }

    private boolean isOpenEndpoint(String path) {
        return OPEN_ENDPOINTS.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String reason) {
        log.debug("Rejecting {} {}: {}", exchange.getRequest().getMethod(), exchange.getRequest().getURI().getPath(), reason);
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    public static class Config {
        // No configuration needed
    }
}
