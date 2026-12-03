package et.bunnabank.customer360.dto;

import java.math.BigDecimal;

public record AlertRuleRequest(
        String code,
        String name,
        String channel,
        String eventType,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        String errorCodePattern,
        String severity,
        Boolean notifyCustomer,
        Boolean notifyOperations,
        String operationsPhone,
        String customerTemplateCode,
        String operationsTemplateCode,
        Integer priority,
        Integer cooldownMinutes,
        Boolean active,
        String description
) {
}
