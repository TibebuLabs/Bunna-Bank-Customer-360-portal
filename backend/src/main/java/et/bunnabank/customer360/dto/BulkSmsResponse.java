package et.bunnabank.customer360.dto;

import java.util.List;

public record BulkSmsResponse(
        String batchId,
        int requested,
        int queued,
        int skipped,
        int invalid,
        int scheduled,
        List<String> skippedPhones
) {
}
