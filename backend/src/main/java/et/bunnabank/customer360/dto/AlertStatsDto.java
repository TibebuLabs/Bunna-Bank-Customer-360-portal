package et.bunnabank.customer360.dto;

import java.util.List;
import java.util.Map;

public record AlertStatsDto(
        long total,
        long open,
        long acknowledged,
        long escalated,
        long resolved,
        long today,
        long critical,
        long high,
        long customerNotified,
        long operationsNotified,
        double notificationRate,
        Map<String, Long> byChannel,
        Map<String, Long> bySeverity,
        Map<String, Long> byEventType,
        Map<String, Long> topErrorCodes,
        List<AlertRecordDto> latest
) {
}
