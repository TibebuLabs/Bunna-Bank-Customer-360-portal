package et.bunnabank.customer360.dto;

import java.time.LocalDateTime;

/**
 * demoOtp is only populated when demo mode is active, so the flow can be shown
 * without a real SMS provider. It is null in production.
 */
public record OtpResponse(
        String message,
        Long requestId,
        String referenceCode,
        LocalDateTime expiresAt,
        String demoOtp
) {
}
