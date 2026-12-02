package et.bunnabank.customer360.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateSmsTemplateRequest(
        @NotBlank(message = "Template code is required") String code,
        @NotBlank(message = "Template name is required") String name,
        @NotBlank(message = "English body is required") String bodyEn,
        String bodyAm,
        String category
) {
}
