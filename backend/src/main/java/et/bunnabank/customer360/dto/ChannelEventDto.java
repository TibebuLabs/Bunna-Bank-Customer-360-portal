package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ChannelEventDto(
        Long id,
        String eventRef,
        String channel,
        String eventType,
        String status,
        String severity,
        String accountNo,
        String customerNo,
        String customerName,
        String phone,
        String branchCode,
        BigDecimal amount,
        String currency,
        String txnRef,
        String errorCode,
        String errorMessage,
        String source,
        String alertReference,
        LocalDateTime occurredAt,
        LocalDateTime receivedAt,
        LocalDateTime processedAt
) {
}
