package be.freedombox.backend.api;

import be.freedombox.backend.dto.AuthDTO;
import be.freedombox.backend.request.AuthRequest;
import be.freedombox.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/login")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public AuthDTO login(@RequestBody @Valid AuthRequest authRequest) {
        return userService.authenticate(authRequest);
    }

    /** success=true als de JwtFilter de token aanvaard heeft (handtekening, vervaldatum, gebruiker, versie). */
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Map<String, Boolean> isAuthenticated(Authentication authentication) {
        boolean ok = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && !authentication.getAuthorities().isEmpty();
        return Map.of("success", ok);
    }
}
