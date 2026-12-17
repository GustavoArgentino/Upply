package br.com.upply.bff;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class ClientsConfig {
    @Bean @Qualifier("core")
    RestClient core(@Value("${upply.services.core}") String url) { return RestClient.create(url); }

    @Bean @Qualifier("ai")
    RestClient ai(@Value("${upply.services.ai}") String url) { return RestClient.create(url); }

    @Bean @Qualifier("opportunities")
    RestClient opportunities(@Value("${upply.services.opportunities}") String url) { return RestClient.create(url); }
}
