package et.bunnabank.customer360.dto;

import java.util.List;

public record TransactionListResponse(List<TransactionDto> transactions, int count) {
}
