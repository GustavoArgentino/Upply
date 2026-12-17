package br.com.upply.opportunities;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Assina o cursor de paginacao devolvido ao cliente: HMAC-SHA256 ligado ao sub, com segredo em memoria
 * gerado na partida. So cursores emitidos por este servico, para o mesmo usuario, sao aceitos.
 * Formato opaco: {cursorDoProvedor}.{mac em base64url}.
 */
@Component
class CursorSigner {
    /** Tamanho do MAC em base64url (32 bytes, sem padding) + separador. */
    static final int OVERHEAD = 44;

    private final byte[] secret = new byte[32];

    CursorSigner() {
        new SecureRandom().nextBytes(secret);
    }

    String sign(String sub, String upstream) {
        return upstream + "." + mac(sub, upstream);
    }

    /** @return o cursor do provedor, ou vazio se a assinatura nao confere (ou e de outro usuario). */
    Optional<String> verify(String sub, String signed) {
        int i = signed.lastIndexOf('.');
        if (i <= 0 || i == signed.length() - 1) return Optional.empty();
        String upstream = signed.substring(0, i);
        byte[] given = signed.substring(i + 1).getBytes(StandardCharsets.UTF_8);
        byte[] expected = mac(sub, upstream).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(given, expected) ? Optional.of(upstream) : Optional.empty();
    }

    private String mac(String sub, String upstream) {
        try {
            Mac m = Mac.getInstance("HmacSHA256");
            m.init(new SecretKeySpec(secret, "HmacSHA256"));
            m.update(sub.getBytes(StandardCharsets.UTF_8));
            m.update((byte) 0);
            m.update(upstream.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(m.doFinal());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
