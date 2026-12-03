package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertRuleDto(
        Long id,
        String code,
        String name,
        String channel,
        String eventType,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        String errorCodePattern,
        String severity,
        boolean notifyCustomer,
        boolean notifyOperations,
        String operationsPhone,
        String customerTemplateCode,
        String operationsTemplateCode,
        int priority,
        int cooldownMinutes,
        boolean active,
        String description,
        LocalDateTime updatedAt
) {
}
