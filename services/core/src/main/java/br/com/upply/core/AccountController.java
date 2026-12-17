package br.com.upply.core;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record AccountExport(OffsetDateTime exportedAt, UserExport user, Profile profile, List<Resume> resumes,
                     List<SavedJob> savedJobs, List<ProgressExportItem> progress) {}

/** Direitos do titular (LGPD): exclusão e portabilidade. O usuário vem sempre do sub do JWT. */
@RestController
class AccountController {
    private static final Logger log = LoggerFactory.getLogger(AccountController.class);

    private final UserRepository users;
    private final ProfileRepository profiles;
    private final ResumeRepository resumes;
    private final SavedJobRepository jobs;
    private final ProgressRepository progress;

    AccountController(UserRepository users, ProfileRepository profiles, ResumeRepository resumes,
                      SavedJobRepository jobs, ProgressRepository progress) {
        this.users = users;
        this.profiles = profiles;
        this.resumes = resumes;
        this.jobs = jobs;
        this.progress = progress;
    }

    @DeleteMapping("/api/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt) {
        if (!users.deleteWithAllData(UUID.fromString(jwt.getSubject()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        log.info("conta excluída");
    }

    @GetMapping("/api/account/export")
    ResponseEntity<AccountExport> export(@AuthenticationPrincipal Jwt jwt) {
        UUID uid = UUID.fromString(jwt.getSubject());
        var user = users.findExport(uid).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var body = new AccountExport(OffsetDateTime.now(ZoneOffset.UTC), user,
            profiles.findByUserId(uid).orElseGet(Profile::empty), resumes.listFull(uid), jobs.list(uid),
            progress.all(uid));
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"upply-meus-dados.json\"")
            .cacheControl(CacheControl.noStore())
            .body(body);
    }
}
