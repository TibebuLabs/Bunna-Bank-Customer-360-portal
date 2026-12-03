package et.bunnabank.customer360.dto;

import java.time.LocalDate;

public record SmsDailyVolumeDto(
        LocalDate date,
        long total,
        long delivered,
        long failed
) {
}
