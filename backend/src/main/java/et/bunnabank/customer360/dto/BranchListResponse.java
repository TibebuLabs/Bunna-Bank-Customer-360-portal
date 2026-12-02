package et.bunnabank.customer360.dto;

import java.util.List;

public record BranchListResponse(List<BranchDto> branches, int count) {
}
