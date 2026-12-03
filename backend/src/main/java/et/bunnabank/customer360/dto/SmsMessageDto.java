package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SmsMessageDto(
        Long id,
        String templateCode,
        String toPhone,
        String body,
        String category,
        String status,
        String provider,
        String providerMessageId,
        int segments,
        BigDecimal cost,
        String requestedBy,
        String approvedBy,
        LocalDateTime createdAt,
        LocalDateTime sentAt,
        LocalDateTime deliveredAt,
        String error,
        String failureCode,
        int attempts,
        int maxAttempts,
        LocalDateTime lastAttemptAt,
        LocalDateTime scheduledAt,
        LocalDateTime nextAttemptAt,
        String priority,
        String batchId,
        String customerNo,
        String language,
        String providerStatus,
        String relatedType,
        String relatedId
) {
}
