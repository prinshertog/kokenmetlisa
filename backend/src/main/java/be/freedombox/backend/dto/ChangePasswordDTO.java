package be.freedombox.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Builder
@Data
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class ChangePasswordDTO {
    @NotBlank
    private String username;
    /** Verplicht bij je eigen wachtwoord; niet nodig als een admin het wachtwoord van iemand anders reset. */
    private String oldPassword;
    @NotBlank
    private String newPassword;
}