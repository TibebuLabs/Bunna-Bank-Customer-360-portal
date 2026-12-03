package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record BulkSmsRequest(
        @NotEmpty(message = "At least one recipient is required")
        @Size(max = 1000, message = "A bulk batch can contain at most 1000 recipients")
        List<String> toPhones,
        String templateCode,
        String message,
        String category,
        String priority,
        LocalDateTime scheduledAt,
        String language,
        String relatedType,
        String relatedId,
        String batchName
) {
}
