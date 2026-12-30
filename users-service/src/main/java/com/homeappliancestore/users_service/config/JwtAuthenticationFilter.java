package com.homeappliancestore.users_service.config;

import com.homeappliancestore.users_service.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro que valida el JWT en cada petición entrante y, si es válido,
 * deja al usuario autenticado en el SecurityContext de Spring Security.
 * No se anota con @Component: se instancia manualmente en SecurityConfig
 * para que se ejecute solo dentro de la cadena de filtros de seguridad.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Leemos el header Authorization; si no trae "Bearer ", dejamos pasar el request
        // sin autenticar (los endpoints públicos funcionan así y los protegidos devolverán 401).
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Quitamos el prefijo "Bearer " para quedarnos solo con el token.
        String token = authHeader.substring(7);
        try {
            // Verificamos firma y expiración; si falla se lanza JwtException.
            Claims claims = jwtService.extractClaims(token);
            String email = claims.getSubject();
            String role = claims.get("role", String.class);

            // Si el token es válido y todavía no hay autenticación en el request,
            // construimos la autenticación con el email y el rol del token.
            if (email != null && role != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        email, null, List.of(new SimpleGrantedAuthority(role)));
                // Adjuntamos datos del request (IP, session) por si Spring los necesita.
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (JwtException | IllegalArgumentException e) {
            // Token inválido o expirado: nos aseguramos de no dejar un contexto autenticado.
            SecurityContextHolder.clearContext();
        }

        // Continuamos con el resto de la cadena de filtros y el controller correspondiente.
        filterChain.doFilter(request, response);
    }
}
