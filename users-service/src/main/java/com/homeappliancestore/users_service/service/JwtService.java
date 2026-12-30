package com.homeappliancestore.users_service.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Servicio encargado de crear y leer tokens JWT con firma HS256.
 * La misma clave se usa para firmar (al generar) y para verificar (al validar).
 */
@Service
public class JwtService {

    // Clave derivada del secret configurado; HS256 exige al menos 256 bits (32 bytes).
    private final SecretKey key;
    // Duración del token en milisegundos, leída de jwt.expiration.
    private final long expiration;

    public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    /**
     * Genera el token firmado:
     * - subject (sub): email del usuario, que identifica al dueño del token
     * - claim "role": rol del usuario (ROLE_USER / ROLE_ADMIN)
     * - issuedAt (iat): fecha de emisión
     * - expiration (exp): fecha hasta la que es válido
     */
    public String generateToken(String email, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiration))
                .signWith(key)
                .compact();
    }

    /**
     * Parsea el token, verifica la firma con la clave y comprueba que no haya expirado.
     * Si la firma no coincide o el token expiró, lanza una excepción (JwtException).
     */
    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}

