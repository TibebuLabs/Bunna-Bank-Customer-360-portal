package et.bunnabank.customer360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Emits both naming styles so the existing React table and older mock adapters work.
 */
public record TransactionDto(
        @JsonProperty("TXN_ID") Long txnId,
        @JsonProperty("TXN_DATE") LocalDateTime txnDate,
        @JsonProperty("TRAN_DATE") LocalDateTime tranDate,
        @JsonProperty("TXN_TYPE") String txnType,
        @JsonProperty("TRAN_TYPE") String tranType,
        @JsonProperty("AMOUNT") BigDecimal amount,
        @JsonProperty("TRAN_AMT") BigDecimal tranAmt,
        @JsonProperty("DESCRIPTION") String description,
        @JsonProperty("REMARKS") String remarks,
        @JsonProperty("CHANNEL") String channel,
        @JsonProperty("STATUS") String status
) {
}
