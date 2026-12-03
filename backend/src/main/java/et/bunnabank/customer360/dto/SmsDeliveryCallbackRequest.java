package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

/**
 * Delivery receipt posted by an SMS gateway.
 */
public record SmsDeliveryCallbackRequest(
        @NotBlank(message = "Provider message id is required") String providerMessageId,
        @NotBlank(message = "Status is required") String status,
        String failureCode,
        String error,
        LocalDateTime occurredAt
) {
}
