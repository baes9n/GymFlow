package com.gymflow.api.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
public class JwtConfig {
    @Bean
    SecretKey jwtSecretKey(@Value("${gymflow.jwt.secret-base64}") String value) {
        byte[] secret;
        try { secret = Base64.getDecoder().decode(value); }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("JWT_SECRET_BASE64 debe contener Base64 valido", ex);
        }
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET_BASE64 debe representar al menos 32 bytes aleatorios");
        }
        return new SecretKeySpec(secret, "HmacSHA256");
    }

    @Bean JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean JwtDecoder jwtDecoder(SecretKey key,
            @Value("${gymflow.jwt.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
}
