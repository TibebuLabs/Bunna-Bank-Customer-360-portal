package et.bunnabank.customer360.dto;

public record CustomerSummaryDto(
        long total,
        long active,
        long frozen,
        long dormant,
        long closed
) {
}
