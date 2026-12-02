package et.bunnabank.customer360.dto;

import java.math.BigDecimal;

public record BranchSummaryDto(
        Integer solId,
        String code,
        String name,
        String amharicName,
        String district,
        String region,
        long total,
        long active,
        long frozen,
        long dormant,
        long closed,
        long lien,
        BigDecimal totalBalance
) {
}
