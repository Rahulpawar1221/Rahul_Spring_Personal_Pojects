package com.example.new_tenant_management_system.Configuration;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class jwt_util {

    private final long EXPIRATION_TIME = 1000 * 60 * 60 * 10; // 10 hours
    private final long RESET_TOKEN_EXPIRATION = 1000 * 60 * 10; // 10 minutes
    private final long REGISTRATION_TOKEN_EXPIRATION = 1000 * 60 * 15; // 15 minutes

    private final SecretKey SECRET_KEY = Keys.hmacShaKeyFor(
            "tms_secret_key_super_secure_2024_do_not_share_x1".getBytes()
    );

    // ===================== LOGIN TOKEN =====================
    public String generateToken(String username, String role) {
        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .claim("purpose", "LOGIN")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SECRET_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    // ===================== REGISTRATION TOKEN =====================
    public String generateRegistrationToken(String email) {
        return Jwts.builder()
                .setSubject(email)
                .claim("purpose", "REGISTRATION")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + REGISTRATION_TOKEN_EXPIRATION))
                .signWith(SECRET_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    
    public boolean validateRegistrationToken(String token, String email) {
        try {
            Claims claims = extractAllClaims(token);
            String purpose = (String) claims.get("purpose");
            String tokenEmail = claims.getSubject();

            return "REGISTRATION".equals(purpose)
                    && tokenEmail.equals(email)
                    && !claims.getExpiration().before(new Date());

        } catch (Exception e) {
            return false;
        }
    }
    
  //+++++++++++++++++++++ Landlord Submit Details Token +++++++++++
    public String generateSubmitLandlordDetailsToken(String email) {
        return Jwts.builder()
                .setSubject(email)
                .claim("purpose", "SUBMIT_LANDLORD_DETAILS")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + REGISTRATION_TOKEN_EXPIRATION))
                .signWith(SECRET_KEY, SignatureAlgorithm.HS256)
                .compact();
    }
    
    public boolean validateSubmitLandlordDetailsToken(String token, String email) {
        try {
            Claims claims = extractAllClaims(token);
            String purpose = (String) claims.get("purpose");
            String tokenEmail = claims.getSubject();

            return "SUBMIT_LANDLORD_DETAILS".equals(purpose)
                    && tokenEmail.equals(email)
                    && !claims.getExpiration().before(new Date());

        } catch (Exception e) {
            return false;
        }
    }

    // ===================== PASSWORD RESET TOKEN =====================
    public String generatePasswordResetToken(String username) {
        return Jwts.builder()
                .setSubject(username)
                .claim("purpose", "PASSWORD_RESET")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + RESET_TOKEN_EXPIRATION))
                .signWith(SECRET_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validatePasswordResetToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            String purpose = (String) claims.get("purpose");
            return "PASSWORD_RESET".equals(purpose)
                    && !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    // ===================== COMMON METHODS =====================
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return (String) extractAllClaims(token).get("role");
    }

    public boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    public boolean validateToken(String token, String username) {
        String extractedUsername = extractUsername(token);
        return extractedUsername.equals(username) && !isTokenExpired(token);
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(SECRET_KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}