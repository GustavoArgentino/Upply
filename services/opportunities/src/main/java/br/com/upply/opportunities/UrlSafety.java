package br.com.upply.opportunities;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Aceita apenas https com host público nomeado (sem IP literal, localhost, credenciais ou porta estranha). */
final class UrlSafety {
    private UrlSafety() {}

    private static final Pattern HOST = Pattern.compile("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$");
    private static final Pattern TLD_HAS_LETTER = Pattern.compile("^.*\\.[a-z0-9-]*[a-z][a-z0-9-]*$");

    /** @return a URL original se segura; senão null. */
    static String safeHttps(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty() || s.length() > 2000) return null;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) <= 0x20 || s.charAt(i) == 0x7f) return null;
        }
        URI u;
        try {
            u = new URI(s);
        } catch (Exception e) {
            return null;
        }
        if (u.getScheme() == null || !u.getScheme().equalsIgnoreCase("https")) return null;
        if (u.getRawUserInfo() != null) return null;
        if (u.getPort() != -1 && u.getPort() != 443) return null;
        String host = u.getHost();
        if (host == null) return null;
        host = host.toLowerCase(Locale.ROOT);
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (!HOST.matcher(host).matches() || !TLD_HAS_LETTER.matcher(host).matches()) return null; // exclui IPs (inclusive decimais)
        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")
            || host.endsWith(".internal") || host.endsWith(".localdomain") || host.endsWith(".lan")
            || host.endsWith(".home.arpa")) return null;
        return s;
    }
}
