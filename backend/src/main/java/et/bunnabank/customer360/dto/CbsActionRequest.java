package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.Size;

public record CbsActionRequest(
        @Size(max = 255, message = "Remarks must be 255 characters or fewer") String remarks
) {
}
