package com.rsp.common;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {
    private final Key key;
    private final long ttl;

    public JwtUtil(@Value("${app.jwt-secret}") String s, @Value("${app.jwt-ttl}") long ttl) {
        this.key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8));
        this.ttl = ttl;
    }

    public String create(Long uid) {
        Date now = new Date();
        return Jwts.builder().setSubject(String.valueOf(uid)).setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + ttl * 1000))
                .signWith(key, SignatureAlgorithm.HS256).compact();
    }

    public Long parse(String t) {
        return Long.valueOf(Jwts.parserBuilder().setSigningKey(key).build()
                .parseClaimsJws(t).getBody().getSubject());
    }

    public long ttl() { return ttl; }
}