package br.com.upply.opportunities;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PingController {
    private final JSearchProperties props;

    PingController(JSearchProperties props) {
        this.props = props;
    }

    /** Só confirma que o JWT funciona e se a integração externa está configurada. */
    @GetMapping("/api/ping")
    Map<String, Object> ping() {
        return Map.of("service", "opportunities", "externalConfigured", props.configured());
    }
}
