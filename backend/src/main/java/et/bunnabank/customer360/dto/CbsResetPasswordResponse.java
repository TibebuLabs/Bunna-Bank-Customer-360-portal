package et.bunnabank.customer360.dto;

public record CbsResetPasswordResponse(
        Long id,
        String userId,
        String fullName,
        String temporaryPassword,
        String message
) {
}
