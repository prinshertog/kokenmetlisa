package be.freedombox.backend.tools;

import be.freedombox.backend.domain.Role;
import be.freedombox.backend.domain.User;
import be.freedombox.backend.repository.UserRepository;
import be.freedombox.backend.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Leest de Bearer-token, controleert handtekening en vervaldatum, en daarna in de database
 * of de gebruiker nog bestaat en of de tokenversie klopt. De rol komt uit de database, niet uit de token.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        JwtService.extractBearer(request.getHeader("Authorization"))
                .flatMap(jwtService::parse)
                .ifPresent(claims -> authenticate(claims, request));
        chain.doFilter(request, response);
    }

    private void authenticate(Claims claims, HttpServletRequest request) {
        String username = claims.getSubject();
        Integer version = claims.get("ver", Integer.class);
        if (username == null || version == null) return;

        User user = userRepository.findByUsername(username);
        if (user == null || user.getTokenVersion() != version) return;

        List<SimpleGrantedAuthority> authorities = Role.parse(user.getRole())
                .map(role -> List.of(new SimpleGrantedAuthority(role.authority())))
                .orElse(List.of());

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(user.getUsername(), null, authorities);
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
