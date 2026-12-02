package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

public record InboundSmsRequest(
        @NotBlank(message = "Sender phone is required") String from,
        @NotBlank(message = "Message text is required") String text
) {
}
