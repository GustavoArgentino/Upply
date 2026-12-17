package br.com.upply.ai;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("upply.gemini")
public record GeminiProperties(
    String apiKey, String baseUrl, String textModel, String ttsModel, String ttsVoice,
    Duration connectTimeout, Duration readTimeout, Duration ttsReadTimeout,
    Integer textPerHour, Integer ttsPerHour, Integer textPerDay, Integer ttsPerDay) {

    public GeminiProperties {
        apiKey = apiKey == null ? "" : apiKey.trim();
        if (baseUrl == null || baseUrl.isBlank()) baseUrl = "https://generativelanguage.googleapis.com/v1beta";
        if (connectTimeout == null) connectTimeout = Duration.ofSeconds(5);
        if (readTimeout == null) readTimeout = Duration.ofSeconds(30);
        if (ttsReadTimeout == null) ttsReadTimeout = Duration.ofSeconds(60);
        if (textPerHour == null) textPerHour = 40;
        if (ttsPerHour == null) ttsPerHour = 30;
        if (textPerDay == null) textPerDay = 1500;
        if (ttsPerDay == null) ttsPerDay = 400;
        if (ttsVoice == null || ttsVoice.isBlank()) ttsVoice = "Kore";
    }

    boolean configured() {
        return !apiKey.isBlank();
    }

    /** Evita que a chave vaze por toString/log. */
    @Override
    public String toString() {
        return "GeminiProperties[textModel=" + textModel + ", ttsModel=" + ttsModel + ", configured=" + configured() + "]";
    }
}
