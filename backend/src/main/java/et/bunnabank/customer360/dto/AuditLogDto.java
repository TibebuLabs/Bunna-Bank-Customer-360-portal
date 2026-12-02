package et.bunnabank.customer360.dto;

import java.time.LocalDateTime;

public record AuditLogDto(
        Long id,
        String actorUsername,
        String action,
        String entityType,
        String entityId,
        String detail,
        String ipAddress,
        LocalDateTime createdAt
) {
}
