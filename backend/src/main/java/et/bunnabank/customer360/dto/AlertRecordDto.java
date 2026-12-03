package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertRecordDto(
        Long id,
        String reference,
        String eventRef,
        String ruleCode,
        String channel,
        String eventType,
        String severity,
        String status,
        String accountNo,
        String customerNo,
        String customerName,
        String phone,
        String branchCode,
        BigDecimal amount,
        String currency,
        String errorCode,
        String errorMessage,
        String summary,
        boolean customerNotified,
        boolean operationsNotified,
        Long customerSmsId,
        Long operationsSmsId,
        String acknowledgedBy,
        LocalDateTime acknowledgedAt,
        String resolvedBy,
        LocalDateTime resolvedAt,
        String resolutionNote,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
