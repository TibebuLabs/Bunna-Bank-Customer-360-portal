package et.bunnabank.customer360.dto;

public record SmsTemplateDto(
        Long id,
        String code,
        String name,
        String bodyEn,
        String bodyAm,
        String category,
        boolean active
) {
}
