package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReportSummaryDto(
        long totalCustomers,
        long totalAccounts,
        long totalBranches,
        long totalDistricts,
        long active,
        long inactive,
        long frozen,
        long dormant,
        long closed,
        long lien,
        BigDecimal totalBalance,
        List<DistrictSummaryDto> districts,
        List<BranchSummaryDto> branches,
        List<DailyTransactionSummaryDto> dailyTransactions
) {
}
