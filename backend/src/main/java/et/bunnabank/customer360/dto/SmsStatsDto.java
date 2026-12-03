package et.bunnabank.customer360.dto;

import java.math.BigDecimal;

public record SmsStatsDto(
        long total,
        long queued,
        long scheduled,
        long sent,
        long delivered,
        long failed,
        long retrying,
        long cancelled,
        long blocked,
        double deliveryRate,
        BigDecimal estimatedCost
) {
}
