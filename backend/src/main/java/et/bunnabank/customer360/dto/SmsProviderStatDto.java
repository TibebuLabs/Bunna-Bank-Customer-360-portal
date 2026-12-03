package et.bunnabank.customer360.dto;

public record SmsProviderStatDto(
        String provider,
        long total,
        long delivered,
        long failed,
        double deliveryRate
) {
}
