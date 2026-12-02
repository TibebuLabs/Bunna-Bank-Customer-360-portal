package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be 2-120 characters")
        String fullName,

        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 60, message = "Username must be 3-60 characters")
        @Pattern(regexp = "[A-Za-z0-9_.]+", message = "Username may contain letters, numbers, underscore and dot")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        String role,

        String branchCode,

        @Email(message = "Invalid email address")
        String email,

        String phone
) {
}
