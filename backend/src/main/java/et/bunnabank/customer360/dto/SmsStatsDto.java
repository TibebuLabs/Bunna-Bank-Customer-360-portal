package et.bunnabank.customer360.dto;

import java.math.BigDecimal;

public record SmsStatsDto(
        long total,
        long queued,
        long sent,
        long delivered,
        long failed,
        BigDecimal estimatedCost
) {
}
