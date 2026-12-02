package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateBranchRequest(
        @NotNull(message = "SOL ID is required") Integer solId,
        @NotBlank(message = "Branch code is required") String code,
        @NotBlank(message = "Branch name is required") String name,
        String amharicName,
        String phone,
        String manager,
        String managerPhone,
        String altPhone,
        String csm,
        String csmPhone,
        String district,
        String region,
        String location
) {
}
