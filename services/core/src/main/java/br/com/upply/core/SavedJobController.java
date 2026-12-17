package br.com.upply.core;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record SavedJobRequest(
    @NotBlank @Size(max = 200) @Pattern(regexp = "^\\P{Cntrl}*$") String externalId,
    @NotBlank @Size(max = 200) @Pattern(regexp = "^\\P{Cntrl}*$") String title,
    @Size(max = 200) @Pattern(regexp = "^\\P{Cntrl}*$") String company,
    @Size(max = 200) @Pattern(regexp = "^\\P{Cntrl}*$") String location,
    @NotBlank @Size(max = 1000) String url,
    @Size(max = 100) @Pattern(regexp = "^\\P{Cntrl}*$") String source) {

    @JsonIgnore
    @AssertTrue(message = "url deve ser https com host público")
    public boolean isUrlPublicHttps() {
        return url == null || url.isBlank() || publicHttps(url);
    }

    static boolean publicHttps(String raw) {
        try {
            if (raw.chars().anyMatch(c -> Character.isISOControl(c) || Character.isWhitespace(c))) {
                return false;
            }
            URI u = new URI(raw);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getUserInfo() != null) {
                return false;
            }
            String host = u.getHost();
            if (host == null || host.isEmpty()) {
                return false;
            }
            host = host.toLowerCase(Locale.ROOT);
            if (host.contains(":") || host.startsWith("[") || host.startsWith(".") || host.endsWith("..")) {
                return false; // IPv6 literal ou host malformado
            }
            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            if (!host.contains(".") || host.equals("localhost") || host.endsWith(".localhost")
                || host.endsWith(".local") || host.endsWith(".internal")) {
                return false;
            }
            // só LDH ASCII (ou punycode) em cada label; recusa IP decimal/hex/octal em qualquer forma
            for (String label : host.split("[.]", -1)) {
                if (label.isEmpty() || label.length() > 63 || !label.matches("[a-z0-9]([a-z0-9-]*[a-z0-9])?")) {
                    return false;
                }
            }
            String tld = host.substring(host.lastIndexOf('.') + 1);
            return tld.matches("[a-z]{2,}|xn--[a-z0-9-]+"); // TLD com letras
        } catch (Exception e) {
            return false;
        }
    }
}

@RestController
class SavedJobController {
    private final SavedJobRepository jobs;

    SavedJobController(SavedJobRepository jobs) {
        this.jobs = jobs;
    }

    @GetMapping("/api/jobs/saved")
    List<SavedJob> list(@AuthenticationPrincipal Jwt jwt) {
        return jobs.list(uid(jwt));
    }

    @PostMapping("/api/jobs/saved")
    ResponseEntity<SavedJob> save(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SavedJobRequest r) {
        var res = jobs.save(uid(jwt), r.externalId(), r.title(), r.company(), r.location(), r.url(), r.source())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                "limite de " + SavedJobRepository.MAX_PER_USER + " vagas salvas atingido"));
        return ResponseEntity.status(res.created() ? HttpStatus.CREATED : HttpStatus.OK).body(res.job());
    }

    @DeleteMapping("/api/jobs/saved/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        UUID jid;
        try {
            jid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!jobs.delete(uid(jwt), jid)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private static UUID uid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
