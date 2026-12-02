package et.bunnabank.customer360.dto;

import java.util.List;

public record CustomerSearchResponse(List<CustomerAccountDto> customers, int count) {
}
