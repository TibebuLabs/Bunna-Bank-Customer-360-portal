package et.bunnabank.customer360.dto;

public record CbsUserStatsDto(
        long total,
        long active,
        long locked
) {
}
