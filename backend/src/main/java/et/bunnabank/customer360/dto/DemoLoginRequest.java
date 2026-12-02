package et.bunnabank.customer360.dto;

/**
 * role is optional. When omitted the demo officer account is used.
 */
public record DemoLoginRequest(String role) {
}
