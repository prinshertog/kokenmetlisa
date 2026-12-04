package be.freedombox.backend.api;

import be.freedombox.backend.dto.ChangePasswordDTO;
import be.freedombox.backend.dto.UserDTO;
import be.freedombox.backend.request.UserRequest;
import be.freedombox.backend.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Toegang per endpoint staat in SecurityConfig: /users/password en /users/logout voor elke rol, de rest alleen ADMIN. */
@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<UserDTO> allUsers() {
        return userService.all();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addUser(@RequestBody @Valid UserRequest userRequest) {
        userService.create(userRequest);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.OK)
    public void updatePassword(Authentication authentication,
                               @RequestBody @Valid ChangePasswordDTO changePasswordDTO) {
        userService.changePassword(authentication.getName(), changePasswordDTO);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication) {
        userService.logout(authentication.getName());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.OK)
    public void deleteUser(Authentication authentication, @RequestBody @NotBlank String username) {
        userService.delete(authentication.getName(), username.trim());
    }
}
