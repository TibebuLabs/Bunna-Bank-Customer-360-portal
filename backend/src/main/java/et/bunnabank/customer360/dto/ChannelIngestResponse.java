package et.bunnabank.customer360.dto;

public record ChannelIngestResponse(
        String eventRef,
        String eventStatus,
        String alertReference,
        String severity,
        String ruleCode,
        boolean customerNotified,
        boolean operationsNotified,
        String message
) {
}
