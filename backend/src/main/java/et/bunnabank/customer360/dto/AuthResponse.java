package et.bunnabank.customer360.dto;

public record AuthResponse(String message, String token, UserDto user) {
}
