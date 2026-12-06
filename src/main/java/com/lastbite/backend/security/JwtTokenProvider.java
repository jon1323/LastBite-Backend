package com.lastbite.backend.security;

import com.lastbite.backend.entity.Member;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long accessTokenExpiration;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}")
            long accessTokenExpiration
    ) {
        this.secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );

        this.accessTokenExpiration = accessTokenExpiration;
    }

    // Access Token 생성
    public String generateAccessToken(Member member) {

        Date now = new Date();

        Date expiration = new Date(
                now.getTime() + accessTokenExpiration
        );

        return Jwts.builder()
                .subject(String.valueOf(member.getId()))
                .issuer("LastBite")
                .claim("role", member.getRole().name())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    // 토큰 정보 추출
    private Claims getClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer("LastBite")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // 회원 ID 추출
    public Long getMemberId(String token) {

        return Long.valueOf(
                getClaims(token).getSubject()
        );
    }

    // 회원 역할 추출
    public String getRole(String token) {

        return getClaims(token)
                .get("role", String.class);
    }

    // 토큰 유효성 검증
    public boolean validateToken(String token) {

        try {
            getClaims(token);
            return true;

        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // 토큰 유효기간 반환
    public long getAccessTokenExpiration() {

        return accessTokenExpiration;
    }
}