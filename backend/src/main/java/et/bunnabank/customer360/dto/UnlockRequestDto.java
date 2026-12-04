package et.bunnabank.customer360.dto;

import java.time.LocalDateTime;

public record UnlockRequestDto(
        Long id,
        String customerName,
        String accountNo,
        String branchCode,
        String requestType,
        String reason,
        String status,
        String requestedBy,
        String verifiedBy,
        String approvedBy,
        String decisionNote,
        String referenceCode,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime completedAt
) {
}
