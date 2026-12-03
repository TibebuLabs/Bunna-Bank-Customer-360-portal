package et.bunnabank.customer360.dto;

import java.util.List;

public record SmsDetailDto(
        SmsMessageDto message,
        List<SmsEventDto> events
) {
}
