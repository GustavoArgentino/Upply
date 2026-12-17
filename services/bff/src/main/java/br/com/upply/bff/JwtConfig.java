package br.com.upply.bff;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
class JwtConfig {

    private static RSAPublicKey pub(String path) throws IOException {
        try (var in = new FileInputStream(path)) {
            return RsaKeyConverters.x509().convert(in);
        }
    }

    private static RSAPrivateKey priv(String path) throws IOException {
        try (var in = new FileInputStream(path)) {
            return RsaKeyConverters.pkcs8().convert(in);
        }
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${upply.jwt.public-key-path}") String pubPath) throws IOException {
        NimbusJwtDecoder d = NimbusJwtDecoder.withPublicKey(pub(pubPath)).build();
        d.setJwtValidator(JwtValidators.createDefaultWithIssuer("upply-bff"));
        return d;
    }

    @Bean
    JwtEncoder jwtEncoder(@Value("${upply.jwt.public-key-path}") String pubPath,
                          @Value("${upply.jwt.private-key-path}") String privPath) throws IOException {
        RSAKey jwk = new RSAKey.Builder(pub(pubPath)).privateKey(priv(privPath)).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }
}
