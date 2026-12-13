package be.freedombox.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

/**
 * Maakt en controleert JWT's.
 * De sleutel komt uit de omgeving (JWT_SECRET, base64, minstens 256 bit), zodat tokens een herstart overleven.
 */
@Component
public class JwtService {
    static final String VERSION_CLAIM = "ver";

    private final SecretKey key;
    private final Duration expiration;

    public JwtService(@Value("${jwt.secret:}") String base64Secret,
                      @Value("${jwt.expiration:PT8H}") Duration expiration) {
        if (base64Secret == null || base64Secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET is niet gezet. Genereer er een met: openssl rand -base64 48");
        }
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(base64Secret.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET moet base64 zijn (openssl rand -base64 48)");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET is te kort: minstens 32 bytes (256 bit) nodig");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expiration = expiration;
    }

    public Duration getExpiration() {
        return expiration;
    }

    public String generateToken(String username, int tokenVersion) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(username)
                .claim(VERSION_CLAIM, tokenVersion)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expiration.toMillis()))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Geeft de claims terug als handtekening en vervaldatum kloppen, anders leeg. */
    public Optional<Claims> parse(String token) {
        try {
            return Optional.of(Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static Optional<String> extractBearer(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) return Optional.empty();
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        return token.isEmpty() ? Optional.empty() : Optional.of(token);
    }
}
