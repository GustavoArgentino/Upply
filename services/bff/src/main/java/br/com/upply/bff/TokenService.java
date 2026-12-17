package br.com.upply.bff;

import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
class TokenService {
    static final String COOKIE = "upply_token";

    private final JwtEncoder encoder;
    private final Duration ttl;
    private final boolean secure;

    TokenService(JwtEncoder encoder, @Value("${upply.jwt.ttl-minutes}") long ttlMinutes,
                 @Value("${upply.cookie-secure}") boolean secure) {
        this.encoder = encoder;
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.secure = secure;
    }

    String issue(String userId, String email) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("upply-bff").subject(userId)
            .issuedAt(now).expiresAt(now.plus(ttl)).claim("email", email).build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    String cookieHeader(String token) {
        return ResponseCookie.from(COOKIE, token).httpOnly(true).secure(secure)
            .sameSite("Lax").path("/").maxAge(ttl).build().toString();
    }

    String clearCookieHeader() {
        return ResponseCookie.from(COOKIE, "").httpOnly(true).secure(secure)
            .sameSite("Lax").path("/").maxAge(0).build().toString();
    }

    static HttpHeaders withCookie(String cookie) {
        var h = new HttpHeaders();
        h.add(HttpHeaders.SET_COOKIE, cookie);
        return h;
    }
}
