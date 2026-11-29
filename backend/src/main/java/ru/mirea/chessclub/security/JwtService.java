package ru.mirea.chessclub.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService{
    private final SecretKey signingKey;
    private final String issuer;
    private final long accessMinutes;

    public JwtService(
        @Value("${app.jwt.secret-base64}") String secretBase64,
        @Value("${app.jwt.issuer}") String issuer,
        @Value("${app.jwt.access-minutes}") long accessMinutes
    ) {
        byte[] secretBytes = Decoders.BASE64.decode(secretBase64);
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
        this.issuer = issuer;
        this.accessMinutes = accessMinutes;
    }
    public String createAccessToken(UserEntity user) {
        Instant now = Instant.now();

        List<String> roles = user.getAccessRoles()
            .stream()
            .map(AccessRole::name)
            .toList();
        return Jwts.builder()
            .subject(user.getPublicId().toString())
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(
                now.plus(accessMinutes, ChronoUnit.MINUTES)
            ))
            .claim("roles", roles)
            .claim("type", "access")
            .signWith(signingKey)
            .compact();
    }

    public UUID readUserId(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(signingKey)
            .requireIssuer(issuer)
            .build()
            .parseSignedClaims(token)
            .getPayload();
        return UUID.fromString(claims.getSubject());
    }
}
