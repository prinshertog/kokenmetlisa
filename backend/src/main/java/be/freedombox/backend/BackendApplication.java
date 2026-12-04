package be.freedombox.backend;

import be.freedombox.backend.domain.Role;
import be.freedombox.backend.domain.User;
import be.freedombox.backend.service.UserService;
import be.freedombox.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CommandLineRunner createTestUser(UserRepository userRepository, PasswordEncoder encoder) {
        boolean createAdminUser = Boolean.parseBoolean(System.getenv("CREATE_ADMIN_USER"));
        return args -> {
            if (createAdminUser) {
                if (!userRepository.existsByUsername("admin")) {
                    // Geen standaardwachtwoord in de code: het moet uit de omgeving komen.
                    String password = System.getenv("ADMIN_PASSWORD");
                    if (password == null || password.length() < UserService.MIN_PASSWORD_LENGTH) {
                        throw new IllegalStateException("CREATE_ADMIN_USER=true vereist ADMIN_PASSWORD (minstens "
                                + UserService.MIN_PASSWORD_LENGTH + " tekens)");
                    }
                    User user = new User("admin", encoder.encode(password), Role.ADMIN.name());
                    userRepository.save(user);
                    System.out.println("Created admin user: " + user.getUsername());
                } else {
                    System.out.println("User already exists");
                }
            }
        };
    }
}
