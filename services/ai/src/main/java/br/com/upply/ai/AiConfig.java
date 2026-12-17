package br.com.upply.ai;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AiConfig {
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
