package be.freedombox.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Builder
@Data
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@AllArgsConstructor(access = AccessLevel.PUBLIC)
@Table(name = "users")
public class User {
    @Id
    private String username;
    @ToString.Exclude
    private String password;
    private String role;
    /**
     * Wordt verhoogd bij logout, wachtwoordwijziging en reset.
     * Tokens met een oudere versie worden geweigerd (server-side intrekken van JWT's).
     */
    @Builder.Default
    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.tokenVersion = 0;
    }
}
