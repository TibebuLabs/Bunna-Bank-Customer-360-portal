package et.bunnabank.customer360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Matches the Oracle/Finacle-style field names the React CustomerCard expects.
 */
public record CustomerAccountDto(
        @JsonProperty("CUST_ID") String custId,
        @JsonProperty("ACCT_NAME") String acctName,
        @JsonProperty("SHORT_NAME") String shortName,
        @JsonProperty("FORACID") String foracid,
        @JsonProperty("ACID") String acid,
        @JsonProperty("PHONE_NO") String phoneNo,
        @JsonProperty("EMAIL") String email,
        @JsonProperty("ADDRESS") String address,
        @JsonProperty("NATIONAL_ID") String nationalId,
        @JsonProperty("SCHM_TYPE") String schmType,
        @JsonProperty("SCHM_CODE") String schmCode,
        @JsonProperty("CURR_CODE") String currCode,
        @JsonProperty("SOL_ID") String solId,
        @JsonProperty("ACCT_STATUS") String acctStatus,
        @JsonProperty("ACCT_OPN_DATE") String acctOpnDate,
        @JsonProperty("LAST_TRAN_DATE") String lastTranDate,
        @JsonProperty("CLRBAL") BigDecimal clrbal,
        @JsonProperty("UNCLRBAL") BigDecimal unclrbal,
        @JsonProperty("LIEN_AMT") BigDecimal lienAmt,
        @JsonProperty("SANCT_LIM") BigDecimal sanctLim,
        @JsonProperty("TOT_WITHDRWL_AMT") BigDecimal totWithdrwlAmt,
        @JsonProperty("TOT_DEPOSIT_AMT") BigDecimal totDepositAmt,
        @JsonProperty("CUST_CONST") String custConst,
        @JsonProperty("LANGUAGE") String language
) {
}
