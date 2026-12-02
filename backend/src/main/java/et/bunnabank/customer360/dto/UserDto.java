package et.bunnabank.customer360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record UserDto(
        Long id,
        String fullName,
        String username,
        String role,
        String roleLabel,
        @JsonProperty("isActive") boolean active,
        String branchCode,
        String district,
        String email,
        String phone,
        List<String> permissions
) {
}
