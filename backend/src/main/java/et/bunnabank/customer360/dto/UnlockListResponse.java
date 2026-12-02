package et.bunnabank.customer360.dto;

import java.util.List;

public record UnlockListResponse(List<UnlockRequestDto> requests, int count) {
}
