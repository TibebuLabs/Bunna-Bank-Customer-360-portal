package et.bunnabank.customer360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record CbsUserDto(
        Long id,
        String userId,
        String fullName,
        String role,
        String roleLabel,
        @JsonProperty("isActive") boolean active,
        String branchCode,
        String district,
        String email,
        String phone,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
