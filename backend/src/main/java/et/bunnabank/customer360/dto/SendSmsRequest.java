package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record SendSmsRequest(
        @NotBlank(message = "Recipient phone is required") String toPhone,
        String templateCode,
        String message,
        String category,
        String relatedType,
        String relatedId,
        String priority,
        LocalDateTime scheduledAt,
        String language
) {
}
