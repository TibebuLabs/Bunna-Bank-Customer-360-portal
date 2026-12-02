package et.bunnabank.customer360.dto;

public record BranchDto(
        Integer solId,
        String code,
        String name,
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
