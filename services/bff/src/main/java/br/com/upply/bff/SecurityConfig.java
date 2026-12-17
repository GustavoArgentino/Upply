package br.com.upply.bff;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableWebSecurity
class SecurityConfig {
    static final int MAX_CONTENT_LENGTH = 256 * 1024;

    /** Rotas publicas nunca leem o cookie, para um token expirado nao bloquear o login. */
    private static boolean isPublic(HttpServletRequest r) {
        String p = r.getRequestURI();
        return p.startsWith("/api/auth/") || p.equals("/api/health") || p.startsWith("/actuator/health");
    }

    @Bean
    BearerTokenResolver bearerTokenResolver() {
        return req -> {
            if (isPublic(req) || req.getCookies() == null) return null;
            for (Cookie c : req.getCookies()) {
                if (TokenService.COOKIE.equals(c.getName()) && !c.getValue().isBlank()) return c.getValue();
            }
            return null;
        };
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, BearerTokenResolver resolver,
                              @Value("${upply.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:8080}") String origins,
                              @Value("${upply.rate.write-per-minute:120}") int writePerMinute,
                              @Value("${upply.rate.auth-per-minute:60}") int authPerMinute,
                              @Value("${upply.trust-proxy:false}") boolean trustProxy) throws Exception {
        List<String> allowed = Arrays.stream(origins.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(f -> f.deny())
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .permissionsPolicyHeader(p -> p.policy("camera=(), geolocation=(), microphone=(self)")))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/**", "/api/health", "/actuator/health").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()).bearerTokenResolver(resolver))
            .addFilterBefore(new BodyLimitFilter(), BearerTokenAuthenticationFilter.class)
            .addFilterBefore(new CsrfHeaderFilter(allowed), BearerTokenAuthenticationFilter.class)
            .addFilterAfter(new RateLimitFilter(writePerMinute, authPerMinute, trustProxy), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    /** Rejeita (413) corpos declarados maiores que 256 KB antes de qualquer controller. */
    static class BodyLimitFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            if (req.getContentLengthLong() > MAX_CONTENT_LENGTH) {
                res.setStatus(413);
                return;
            }
            chain.doFilter(req, res);
        }
    }

    /**
     * Defesa contra CSRF: metodos que alteram estado exigem X-Upply-Client, nao podem vir de
     * Sec-Fetch-Site: cross-site e, se houver Origin, ele deve ser o proprio Host ou uma origem permitida.
     */
    static class CsrfHeaderFilter extends OncePerRequestFilter {
        private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");
        private final List<String> allowedOrigins;

        CsrfHeaderFilter(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            if (!SAFE.contains(req.getMethod()) && !acceptable(req)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            chain.doFilter(req, res);
        }

        private boolean acceptable(HttpServletRequest req) {
            if (req.getHeader("X-Upply-Client") == null) return false;
            if ("cross-site".equalsIgnoreCase(req.getHeader("Sec-Fetch-Site"))) return false;
            String origin = req.getHeader("Origin");
            if (origin == null) return true;
            if (allowedOrigins.contains(origin)) return true;
            try {
                String host = req.getHeader("Host");
                return host != null && host.equalsIgnoreCase(URI.create(origin).getAuthority());
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
    }

    /**
     * Limite de escritas: por "sub" do JWT (nao-GET) e por IP em /api/auth/**.
     * Por padrao usa getRemoteAddr(): X-Forwarded-For nao e confiavel. Atras do Caddy (mesma maquina)
     * ligue upply.trust-proxy: so entao, e so se a conexao vier do loopback, usa o ultimo valor do
     * X-Forwarded-For (o que o proxy acrescentou/definiu).
     */
    static class RateLimitFilter extends OncePerRequestFilter {
        private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");
        private final SlidingWindowLimiter writes, auth;
        private final boolean trustProxy;

        RateLimitFilter(int writePerMinute, int authPerMinute) {
            this(writePerMinute, authPerMinute, false);
        }

        RateLimitFilter(int writePerMinute, int authPerMinute, boolean trustProxy) {
            this.writes = new SlidingWindowLimiter(writePerMinute, 60_000);
            this.auth = new SlidingWindowLimiter(authPerMinute, 60_000);
            this.trustProxy = trustProxy;
        }

        static String clientIp(HttpServletRequest req, boolean trustProxy) {
            String remote = req.getRemoteAddr();
            boolean loopback = "127.0.0.1".equals(remote) || "::1".equals(remote) || "0:0:0:0:0:0:0:1".equals(remote);
            if (!trustProxy || !loopback) return remote;
            String xff = req.getHeader("X-Forwarded-For");
            if (xff == null || xff.isBlank()) return remote;
            String[] parts = xff.split(",");
            String last = parts[parts.length - 1].trim();
            return last.isEmpty() ? remote : last;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            long wait = 0;
            long now = System.currentTimeMillis();
            if (req.getRequestURI().startsWith("/api/auth/")) {
                wait = auth.tryAcquire(clientIp(req, trustProxy), now);
            } else if (!SAFE.contains(req.getMethod())
                    && SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken t
                    && t.getToken().getSubject() != null) {
                wait = writes.tryAcquire(t.getToken().getSubject(), now);
            }
            if (wait > 0) {
                res.setStatus(429);
                res.setHeader("Retry-After", String.valueOf(wait));
                return;
            }
            chain.doFilter(req, res);
        }
    }
}
