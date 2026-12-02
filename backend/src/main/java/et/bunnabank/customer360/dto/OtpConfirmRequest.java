package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

public record OtpConfirmRequest(@NotBlank(message = "OTP code is required") String code) {
}
