package com.traffic.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    @Value("${security.jwt.secret:dHJhZmZpYy1kaXNwYXRjaC1qd3Qtc2VjcmV0LXRyYWZmaWMtYmFzZTY0LTEyMzQ1Ng==}")
    private String secret;

    @Value("${security.jwt.expire-hours:12}")
    private long expireHours;

    @Value("${security.jwt.issuer:traffic-backend}")
    private String issuer;

    public String createToken(SecurityUser user) {
        Instant now = Instant.now();
        Instant expireAt = now.plus(Duration.ofHours(expireHours));
        List<String> authorities = user.getAuthorities().stream().map(Object::toString).toList();
        return Jwts.builder()
                .issuer(issuer)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expireAt))
                .claim("uid", user.getUserId())
                .claim("uname", user.getUsername())
                .claim("nickname", user.getNickname())
                .claim("roleId", user.getRoleId())
                .claim("roleCode", user.getRoleCode())
                .claim("authorities", authorities)
                .signWith(getKey())
                .compact();
    }

    public AuthenticatedUser parseToken(String token) {
        Claims claims = getClaims(token);
        @SuppressWarnings("unchecked")
        List<String> authorities = claims.get("authorities", List.class);
        Collection<SimpleGrantedAuthority> grantedAuthorities = authorities.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new AuthenticatedUser(
                claims.get("uid", Long.class),
                claims.get("uname", String.class),
                claims.get("nickname", String.class),
                claims.get("roleId", Long.class),
                claims.get("roleCode", String.class),
                claims.getId(),
                grantedAuthorities
        );
    }

    public long getRemainingMillis(String token) {
        Claims claims = getClaims(token);
        return claims.getExpiration().getTime() - System.currentTimeMillis();
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }
}
