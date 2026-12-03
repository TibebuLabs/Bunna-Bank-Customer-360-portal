package et.bunnabank.customer360.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record SmsAnalyticsDto(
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
        BigDecimal estimatedCost,
        Map<String, Long> byStatus,
        Map<String, Long> byCategory,
        Map<String, Long> failureReasons,
        List<SmsDailyVolumeDto> daily,
        List<SmsProviderStatDto> providers
) {
}
