package be.freedombox.backend.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * Rollen in de applicatie.
 * ADMIN: alles, ook gebruikersbeheer. USER: gerechten en categorieën beheren, eigen wachtwoord wijzigen.
 */
public enum Role {
    ADMIN,
    USER;

    public static Optional<Role> parse(String value) {
        if (value == null) return Optional.empty();
        try {
            return Optional.of(Role.valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
