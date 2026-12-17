package br.com.upply.ai;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AiController {
    private final AiService service;
    private final GeminiProperties props;

    AiController(AiService service, GeminiProperties props) {
        this.service = service;
        this.props = props;
    }

    @GetMapping("/api/ai/status")
    Map<String, Object> status() {
        return Map.of("configured", props.configured(), "textModel", String.valueOf(props.textModel()),
            "ttsModel", String.valueOf(props.ttsModel()));
    }

    @PostMapping("/api/ai/chat")
    Dtos.ChatReply chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.ChatRequest r) {
        return service.chat(jwt.getSubject(), r);
    }

    @PostMapping("/api/ai/resume/analyze")
    Dtos.ResumeAnalysis resume(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.ResumeRequest r) {
        return service.analyzeResume(jwt.getSubject(), r);
    }

    @PostMapping("/api/ai/interview/feedback")
    Dtos.InterviewFeedback interview(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.InterviewRequest r) {
        return service.interview(jwt.getSubject(), r);
    }

    @PostMapping("/api/ai/message")
    Dtos.MessageResult message(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.MessageRequest r) {
        return service.message(jwt.getSubject(), r);
    }

    @PostMapping("/api/ai/glossary")
    Dtos.GlossaryResult glossary(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.GlossaryRequest r) {
        return service.glossary(jwt.getSubject(), r);
    }

    @PostMapping(value = "/api/ai/tts", produces = "audio/wav")
    ResponseEntity<byte[]> tts(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.TtsRequest r) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("audio/wav"))
            .cacheControl(CacheControl.noStore()).body(service.tts(jwt.getSubject(), r));
    }
}
