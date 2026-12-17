package br.com.upply.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record ProfileRequest(
    @Size(max = 300) String ageRange, @Size(max = 300) String education, @Size(max = 300) String course,
    @Size(max = 300) String experience, @Size(max = 300) String selection, @Size(max = 300) String hasResume,
    @Size(max = 300) String resumeKnowledge, @Size(max = 300) String interviewReady, @Size(max = 300) String goal,
    @Size(max = 30) List<@Size(max = 100) String> interests,
    @Size(max = 30) List<@Size(max = 100) String> seeking,
    @Size(max = 30) List<@Size(max = 100) String> difficulties,
    @Size(max = 30) List<@Size(max = 100) String> skills,
    @Size(max = 30) List<@Size(max = 100) String> learnNow,
    Map<String, Object> extra, Boolean onboardingCompleted) {}

@RestController
class ProfileController {
    private static final int MAX_EXTRA_BYTES = 8 * 1024;

    private final ProfileRepository profiles;
    private final ObjectMapper mapper;

    ProfileController(ProfileRepository profiles, ObjectMapper mapper) {
        this.profiles = profiles;
        this.mapper = mapper;
    }

    /** Sempre o perfil do usuário do token; sem linha, devolve perfil vazio (sem criar). */
    @GetMapping("/api/profile")
    Profile get(@AuthenticationPrincipal Jwt jwt) {
        return profiles.findByUserId(UUID.fromString(jwt.getSubject())).orElseGet(Profile::empty);
    }

    @PutMapping("/api/profile")
    Profile put(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileRequest r) {
        Map<String, Object> extra = r.extra() == null ? Map.of() : r.extra();
        try {
            if (mapper.writeValueAsString(extra).getBytes(StandardCharsets.UTF_8).length > MAX_EXTRA_BYTES) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "extra excede 8 KB");
            }
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "extra inválido");
        }
        var p = new Profile(r.ageRange(), r.education(), r.course(), r.experience(), r.selection(),
            r.hasResume(), r.resumeKnowledge(), r.interviewReady(), r.goal(),
            nn(r.interests()), nn(r.seeking()), nn(r.difficulties()), nn(r.skills()), nn(r.learnNow()),
            extra, Boolean.TRUE.equals(r.onboardingCompleted()));
        return profiles.upsert(UUID.fromString(jwt.getSubject()), p);
    }

    private static List<String> nn(List<String> l) {
        return l == null ? List.of() : l;
    }
}
