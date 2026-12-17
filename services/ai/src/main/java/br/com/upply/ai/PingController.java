package br.com.upply.ai;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PingController {
    private final GeminiProperties props;

    PingController(GeminiProperties props) {
        this.props = props;
    }

    /** Confirma que o JWT funciona e se a integração externa está configurada. */
    @GetMapping("/api/ping")
    Map<String, Object> ping() {
        return Map.of("service", "ai", "externalConfigured", props.configured());
    }
}
