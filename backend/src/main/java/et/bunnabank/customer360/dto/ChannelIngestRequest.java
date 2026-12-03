package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uniform event envelope accepted from every bank channel. A gateway only has
 * to provide channel + eventType; the service enriches the customer, account,
 * branch and severity from core banking data.
 */
public record ChannelIngestRequest(
        String eventRef,
        @NotBlank(message = "Channel is required") String channel,
        @NotBlank(message = "Event type is required") String eventType,
        String accountNo,
        String customerNo,
        String phone,
        String branchCode,
        BigDecimal amount,
        String currency,
        String txnRef,
        String errorCode,
        String errorMessage,
        String source,
        String payload,
        LocalDateTime occurredAt,
        String dedupeKey,
        Boolean notifyCustomer,
        Boolean notifyOperations
) {
}
