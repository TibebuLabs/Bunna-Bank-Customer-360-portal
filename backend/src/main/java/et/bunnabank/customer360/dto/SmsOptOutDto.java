package et.bunnabank.customer360.dto;

import java.time.LocalDateTime;

public record SmsOptOutDto(
        Long id,
        String phone,
        boolean active,
        String reason,
        String source,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
