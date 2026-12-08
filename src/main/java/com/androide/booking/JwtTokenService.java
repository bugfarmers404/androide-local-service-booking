package com.androide.booking;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long expirationMs;

    public JwtTokenService(JwtEncoder encoder, JwtDecoder decoder,
                           @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.expirationMs = expirationMs;
    }

    public String issue(long userId, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("local-service-booking")
                .subject(Long.toString(userId)).id(UUID.randomUUID().toString())
                .claim("role", role).issuedAt(now).expiresAt(now.plusMillis(expirationMs)).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long userId(String token) {
        try { return Long.parseLong(decoder.decode(token).getSubject()); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired access token"); }
    }

    public long expirationMs() { return expirationMs; }
}
