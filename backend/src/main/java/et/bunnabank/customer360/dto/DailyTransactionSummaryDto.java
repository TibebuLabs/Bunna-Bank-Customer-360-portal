package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyTransactionSummaryDto(
        LocalDate date,
        long transactionCount,
        BigDecimal transactionAmount,
        long failedCount,
        BigDecimal failedAmount
) {
}
