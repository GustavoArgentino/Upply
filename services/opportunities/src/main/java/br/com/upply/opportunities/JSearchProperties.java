package br.com.upply.opportunities;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("upply.jsearch")
public record JSearchProperties(
    String apiKey, String host, String baseUrl, Duration connectTimeout, Duration readTimeout,
    Integer perHour, Integer perDay, Integer perMonth, Integer monthlyCap, Duration cacheTtl, Integer cacheMax, String searchPath) {

    public JSearchProperties {
        apiKey = apiKey == null ? "" : apiKey.trim();
        if (host == null || host.isBlank()) host = "jsearch.p.rapidapi.com";
        if (baseUrl == null || baseUrl.isBlank()) baseUrl = "https://jsearch.p.rapidapi.com";
        if (searchPath == null || !searchPath.startsWith("/")) searchPath = "/search-v2";
        if (connectTimeout == null) connectTimeout = Duration.ofSeconds(5);
        if (readTimeout == null) readTimeout = Duration.ofSeconds(20);
        if (perHour == null) perHour = 8;
        if (perDay == null) perDay = 10;
        if (perMonth == null) perMonth = 40;
        if (monthlyCap == null) monthlyCap = 180;
        if (cacheTtl == null) cacheTtl = Duration.ofHours(12);
        if (cacheMax == null) cacheMax = 200;
    }

    boolean configured() {
        return !apiKey.isBlank();
    }

    /** Evita que a chave vaze por toString/log. */
    @Override
    public String toString() {
        return "JSearchProperties[host=" + host + ", configured=" + configured() + ", perHour=" + perHour + ", perDay=" + perDay + ", perMonth=" + perMonth
            + ", monthlyCap=" + monthlyCap + "]";
    }
}
