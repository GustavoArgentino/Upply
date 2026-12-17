package br.com.upply.core;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.interfaces.RSAPublicKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    JwtDecoder jwtDecoder(@Value("${upply.jwt.public-key-path}") String path) throws IOException {
        try (var in = new FileInputStream(path)) {
            RSAPublicKey key = RsaKeyConverters.x509().convert(in);
            NimbusJwtDecoder d = NimbusJwtDecoder.withPublicKey(key).build();
            d.setJwtValidator(JwtValidators.createDefaultWithIssuer("upply-bff"));
            return d;
        }
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, @Value("${upply.internal-api-key}") String internalKey) throws Exception {
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health", "/internal/**").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
            .addFilterBefore(new InternalKeyFilter(internalKey), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    /** Protege /internal/** com chave compartilhada entre o BFF e o core. */
    static class InternalKeyFilter extends OncePerRequestFilter {
        private final byte[] key;

        InternalKeyFilter(String key) {
            this.key = key.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            if (req.getRequestURI().startsWith("/internal/")) {
                String sent = req.getHeader("X-Internal-Key");
                boolean ok = key.length > 0 && sent != null
                    && MessageDigest.isEqual(key, sent.getBytes(StandardCharsets.UTF_8));
                if (!ok) {
                    res.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            }
            chain.doFilter(req, res);
        }
    }
}
