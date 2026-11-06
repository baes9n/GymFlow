package com.gymflow.api.service;

import com.gymflow.api.model.Usuario;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final String issuer;
    private final long minutes;

    public JwtService(JwtEncoder encoder,
            @Value("${gymflow.jwt.issuer}") String issuer,
            @Value("${gymflow.jwt.expiration-minutes}") long minutes) {
        if (minutes < 1 || minutes > 1440) {
            throw new IllegalStateException("La expiracion JWT debe estar entre 1 y 1440 minutos");
        }
        this.encoder = encoder;
        this.issuer = issuer;
        this.minutes = minutes;
    }

    public String emitir(Usuario u) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(now.plus(minutes, ChronoUnit.MINUTES))
                .subject(u.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("role", u.getRol().name())
                .claim("cv",u.getCredencialVersion())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
    public long expiresIn() { return minutes * 60; }
}
