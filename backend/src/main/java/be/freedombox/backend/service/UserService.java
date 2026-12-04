package be.freedombox.backend.service;

import be.freedombox.backend.domain.Role;
import be.freedombox.backend.domain.User;
import be.freedombox.backend.dto.AuthDTO;
import be.freedombox.backend.dto.ChangePasswordDTO;
import be.freedombox.backend.dto.UserDTO;
import be.freedombox.backend.exception.*;
import be.freedombox.backend.repository.UserRepository;
import be.freedombox.backend.request.AuthRequest;
import be.freedombox.backend.request.UserRequest;
import be.freedombox.backend.security.JwtService;
import be.freedombox.backend.security.LoginRateLimiter;
import be.freedombox.backend.tools.Mapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserService {
    public static final int MIN_PASSWORD_LENGTH = 12;
    private static final String INVALID_LOGIN = "Invalid username or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter rateLimiter;
    /** Hash om tegen te vergelijken als de gebruiker niet bestaat, zodat de responstijd niets verraadt. */
    private final String dummyHash;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, LoginRateLimiter rateLimiter) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public User findByUsername(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null)
            throw new ObjectDoesNotExistException("There is no user with username " + username);
        return user;
    }

    public AuthDTO authenticate(AuthRequest authRequest) {
        String username = authRequest.getUsername();
        if (rateLimiter.isBlocked(username))
            throw new TooManyRequestsException("Too many failed login attempts, try again later");

        User user = userRepository.findByUsername(username);
        boolean passwordOk = passwordEncoder.matches(authRequest.getPassword(),
                user != null ? user.getPassword() : dummyHash);
        if (user == null || !passwordOk || Role.parse(user.getRole()).isEmpty()) {
            rateLimiter.recordFailure(username);
            throw new UnAuthorizedException(INVALID_LOGIN);
        }
        rateLimiter.recordSuccess(username);
        String token = jwtService.generateToken(user.getUsername(), user.getTokenVersion());
        return Mapper.toAuthDTO(token, user.getRole());
    }

    public List<UserDTO> all() {
        return userRepository.findAll()
                .stream()
                .map(Mapper::toUserDTO)
                .toList();
    }

    public void create(UserRequest userRequest) {
        Role role = Role.parse(userRequest.getRole())
                .orElseThrow(() -> new IllegalInputException("Role must be ADMIN or USER"));
        validatePassword(userRequest.getPassword());
        if (userRepository.existsByUsername(userRequest.getUsername()))
            throw new ObjectAlreadyExistsException("Username already exists");
        userRepository.save(new User(
                userRequest.getUsername(),
                passwordEncoder.encode(userRequest.getPassword()),
                role.name()
        ));
    }

    @Transactional
    public void delete(String currentUsername, String username) {
        if (username.equals(currentUsername))
            throw new IllegalInputException("You cannot delete your own account");
        User user = findByUsername(username);
        if (isAdmin(user) && countAdmins() <= 1)
            throw new IllegalInputException("You cannot delete the last admin");
        userRepository.delete(user);
    }

    /**
     * Eigen wachtwoord: het oude wachtwoord is verplicht.
     * Admin die het wachtwoord van iemand anders reset: het oude wachtwoord is niet nodig.
     * In beide gevallen worden alle bestaande tokens van die gebruiker ingetrokken.
     */
    @Transactional
    public void changePassword(String currentUsername, ChangePasswordDTO dto) {
        User currentUser = findByUsername(currentUsername);
        boolean self = dto.getUsername().equals(currentUser.getUsername());
        if (!self && !isAdmin(currentUser))
            throw new ForbiddenException("You do not have permission to access this resource");

        User user = findByUsername(dto.getUsername());
        if (self) {
            if (dto.getOldPassword() == null || !passwordEncoder.matches(dto.getOldPassword(), user.getPassword()))
                throw new IllegalInputException("Old password is wrong");
            if (dto.getNewPassword().equals(dto.getOldPassword()))
                throw new IllegalInputException("New password cannot be the old password");
        }
        validatePassword(dto.getNewPassword());
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }

    /** Trekt alle tokens van deze gebruiker in (uitloggen op elk toestel). */
    @Transactional
    public void logout(String currentUsername) {
        User user = findByUsername(currentUsername);
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }

    private static boolean isAdmin(User user) {
        return Role.parse(user.getRole()).filter(r -> r == Role.ADMIN).isPresent();
    }

    private long countAdmins() {
        return userRepository.findAll().stream().filter(UserService::isAdmin).count();
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH)
            throw new IllegalInputException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
    }
}
