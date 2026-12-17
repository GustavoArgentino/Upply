package br.com.upply.bff;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Login com Google (authorization code + PKCE). O BFF troca o codigo, le o perfil
 * no endpoint userinfo do Google (via TLS), cria/atualiza o usuario no core e emite o JWT proprio.
 */
@RestController
class GoogleAuthController {
    private static final String STATE_COOKIE = "upply_oauth_state";
    private static final String VERIFIER_COOKIE = "upply_oauth_verifier";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger log = LoggerFactory.getLogger(GoogleAuthController.class);

    private final RestClient core;
    private final RestClient google = RestClient.create();
    private final TokenService tokens;
    private final String internalKey, clientId, clientSecret, redirectUri, frontendUrl;
    private final boolean secure;

    GoogleAuthController(@Qualifier("core") RestClient core, TokenService tokens,
                         @Value("${upply.internal-api-key}") String internalKey,
                         @Value("${upply.google.client-id}") String clientId,
                         @Value("${upply.google.client-secret}") String clientSecret,
                         @Value("${upply.google.redirect-uri}") String redirectUri,
                         @Value("${upply.frontend-url}") String frontendUrl,
                         @Value("${upply.cookie-secure}") boolean secure) {
        this.core = core; this.tokens = tokens; this.internalKey = internalKey;
        this.clientId = clientId; this.clientSecret = clientSecret;
        this.redirectUri = redirectUri; this.frontendUrl = frontendUrl; this.secure = secure;
    }

    private boolean configured() {
        return !clientId.isBlank() && !clientSecret.isBlank();
    }

    private static String randomToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String enc(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }

    private String shortCookie(String name, String value, long seconds) {
        return ResponseCookie.from(name, value).httpOnly(true).secure(secure).sameSite("Lax")
            .path("/api/auth/google").maxAge(Duration.ofSeconds(seconds)).build().toString();
    }

    @GetMapping("/api/auth/google/login")
    ResponseEntity<?> login() throws Exception {
        if (!configured()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Login com Google nao configurado"));
        }
        String state = randomToken();
        String verifier = randomToken();
        String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        String url = "https://accounts.google.com/o/oauth2/v2/auth?response_type=code"
            + "&client_id=" + enc(clientId) + "&redirect_uri=" + enc(redirectUri)
            + "&scope=" + enc("openid email profile") + "&state=" + enc(state)
            + "&code_challenge=" + challenge + "&code_challenge_method=S256&prompt=select_account";
        var h = new HttpHeaders();
        h.add(HttpHeaders.SET_COOKIE, shortCookie(STATE_COOKIE, state, 600));
        h.add(HttpHeaders.SET_COOKIE, shortCookie(VERIFIER_COOKIE, verifier, 600));
        h.setLocation(URI.create(url));
        return ResponseEntity.status(HttpStatus.FOUND).headers(h).build();
    }

    @GetMapping("/api/auth/google/callback")
    ResponseEntity<?> callback(@RequestParam(required = false) String code,
                               @RequestParam(required = false) String state,
                               @RequestParam(required = false) String error,
                               @CookieValue(name = STATE_COOKIE, required = false) String stateCookie,
                               @CookieValue(name = VERIFIER_COOKIE, required = false) String verifier) {
        if (!configured()) return redirect("login_indisponivel", null);
        if (error != null || code == null || state == null || stateCookie == null || verifier == null
                || !MessageDigest.isEqual(state.getBytes(StandardCharsets.UTF_8), stateCookie.getBytes(StandardCharsets.UTF_8))) {
            return redirect("login_cancelado", null);
        }
        try {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("code", code);
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            form.add("redirect_uri", redirectUri);
            form.add("grant_type", "authorization_code");
            form.add("code_verifier", verifier);
            @SuppressWarnings("unchecked")
            Map<String, Object> tok = google.post().uri("https://oauth2.googleapis.com/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);

            @SuppressWarnings("unchecked")
            Map<String, Object> info = google.get().uri("https://openidconnect.googleapis.com/v1/userinfo")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tok.get("access_token")).retrieve().body(Map.class);

            if (!Boolean.TRUE.equals(info.get("email_verified"))) return redirect("email_nao_verificado", null);

            Map<String, Object> body = new java.util.HashMap<>();
            body.put("googleSub", "google:" + info.get("sub"));
            body.put("email", info.get("email"));
            body.put("name", info.get("name"));
            body.put("pictureUrl", null); // minimizacao (LGPD): a foto nao e usada
            @SuppressWarnings("unchecked")
            Map<String, Object> user = core.post().uri("/internal/users/upsert")
                .header("X-Internal-Key", internalKey).body(body).retrieve().body(Map.class);

            String jwt = tokens.issue((String) user.get("id"), (String) user.get("email"));
            return redirect(null, jwt);
        } catch (Exception e) {
            // Sem segredos: so o tipo do erro e a mensagem (status HTTP e corpo de erro do Google/core).
            log.warn("Login Google falhou: {}: {}", e.getClass().getSimpleName(), e.getMessage());
            return redirect("login_falhou", null);
        }
    }

    /** Volta ao front; em erro, anexa ?erro=... e limpa os cookies temporarios. */
    private ResponseEntity<Void> redirect(String erro, String jwt) {
        var h = new HttpHeaders();
        h.add(HttpHeaders.SET_COOKIE, shortCookie(STATE_COOKIE, "", 0));
        h.add(HttpHeaders.SET_COOKIE, shortCookie(VERIFIER_COOKIE, "", 0));
        if (jwt != null) h.add(HttpHeaders.SET_COOKIE, tokens.cookieHeader(jwt));
        String base = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        h.setLocation(URI.create(erro == null ? frontendUrl : base + "/entrar?erro=" + erro));
        return ResponseEntity.status(HttpStatus.FOUND).headers(h).build();
    }
}
