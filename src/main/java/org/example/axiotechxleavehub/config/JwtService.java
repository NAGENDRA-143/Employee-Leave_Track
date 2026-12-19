package org.example.axiotechxleavehub.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.example.axiotechxleavehub.entity.Employee;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-expiration}")
    private long accessExpiration;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;


    // Generate Access Token

    public String generateAccessToken(Employee employee) {

        return generateToken(
                employee,
                accessExpiration,
                "ACCESS"
        );
    }


    // Generate Refresh Token

    public String generateRefreshToken(Employee employee) {

        return generateToken(
                employee,
                refreshExpiration,
                "REFRESH"
        );
    }


    // Common Token Generation

    private String generateToken(
            Employee employee,
            long expiration,
            String tokenType) {

        Date now = new Date();

        return Jwts.builder()
                .subject(employee.getId().toString())
                .claim("email", employee.getEmail())
                .claim("role", employee.getRole().name())
                .claim("tokenType", tokenType)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiration))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }


    // Extract Employee ID

    public UUID extractEmployeeId(String token) {

        return UUID.fromString(
                extractClaims(token).getSubject()
        );
    }


    // Validate Access Token

    public boolean isAccessTokenValid(
            String token, Employee employee) {

        return isTokenValid(token, employee, "ACCESS");
    }


    // Validate Refresh Token

    public boolean isRefreshTokenValid(
            String token, Employee employee) {

        return isTokenValid(token, employee, "REFRESH");
    }


    // Common Token Validation

    private boolean isTokenValid(
            String token,
            Employee employee,
            String tokenType) {

        Claims claims = extractClaims(token);

        return employee.getId().toString()
                .equals(claims.getSubject())

                && tokenType.equals(
                claims.get("tokenType", String.class))

                && claims.getExpiration() != null

                && claims.getExpiration().after(new Date());
    }


    // Extract and Verify Claims

    private Claims extractClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }


    // Get Secret Signing Key

    private SecretKey getSigningKey() {

        byte[] keyBytes = Decoders.BASE64.decode(secret);

        return Keys.hmacShaKeyFor(keyBytes);
    }
}
