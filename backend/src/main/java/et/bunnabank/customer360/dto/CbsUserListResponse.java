package et.bunnabank.customer360.dto;

import java.util.List;

public record CbsUserListResponse(
        List<CbsUserDto> users,
        long total
) {
}
