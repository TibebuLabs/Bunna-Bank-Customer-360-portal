package et.bunnabank.customer360.dto;

import java.math.BigDecimal;

public record DistrictSummaryDto(
        String district,
        long branches,
        long total,
        long active,
        long frozen,
        long dormant,
        long closed,
        long lien,
        BigDecimal totalBalance
) {
}
