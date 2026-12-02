package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateUnlockRequest(
        @NotBlank(message = "Account number is required") String accountNo,
        @NotBlank(message = "Request type is required") String requestType,
        @NotBlank(message = "Reason is required") String reason
) {
}
