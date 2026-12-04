package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CbsUnlockRequest(
        @NotBlank(message = "User ID is required") String userId,
        @Size(max = 255, message = "Remarks must be 255 characters or fewer") String remarks
) {
}
