package et.bunnabank.customer360.dto;

import java.time.LocalDateTime;

public record SmsEventDto(
        Long id,
        Long messageId,
        String eventType,
        String detail,
        String actor,
        String providerMessageId,
        LocalDateTime occurredAt
) {
}
