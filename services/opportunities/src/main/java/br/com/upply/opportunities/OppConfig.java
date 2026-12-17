package br.com.upply.opportunities;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OppConfig {
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
