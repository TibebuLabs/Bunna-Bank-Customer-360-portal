package et.bunnabank.customer360.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "accounts")
public class Account extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "account_no", nullable = false, unique = true, length = 30)
    private String accountNo;

    @Column(name = "internal_account_id", length = 30)
    private String internalAccountId;

    @Column(name = "account_type", length = 30)
    private String accountType;

    @Column(name = "scheme_type", length = 10)
    private String schemeType;

    @Column(name = "scheme_code", length = 10)
    private String schemeCode;

    @Column(name = "currency", length = 5)
    private String currency = "ETB";

    @Column(name = "branch_code", length = 20)
    private String branchCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "open_date")
    private LocalDate openDate;

    @Column(name = "last_transaction_date")
    private LocalDate lastTransactionDate;

    @Column(name = "clear_balance", precision = 18, scale = 2)
    private BigDecimal clearBalance = BigDecimal.ZERO;

    @Column(name = "unclear_balance", precision = 18, scale = 2)
    private BigDecimal unclearBalance = BigDecimal.ZERO;

    @Column(name = "lien_amount", precision = 18, scale = 2)
    private BigDecimal lienAmount = BigDecimal.ZERO;

    @Column(name = "sanctioned_limit", precision = 18, scale = 2)
    private BigDecimal sanctionedLimit = BigDecimal.ZERO;

    @Column(name = "total_deposit_amount", precision = 18, scale = 2)
    private BigDecimal totalDepositAmount = BigDecimal.ZERO;

    @Column(name = "total_withdrawal_amount", precision = 18, scale = 2)
    private BigDecimal totalWithdrawalAmount = BigDecimal.ZERO;

    public String getMaskedAccountNo() {
        if (accountNo == null || accountNo.length() <= 5) return accountNo;
        return "****" + accountNo.substring(accountNo.length() - 5);
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public String getAccountNo() {
        return accountNo;
    }

    public void setAccountNo(String accountNo) {
        this.accountNo = accountNo;
    }

    public String getInternalAccountId() {
        return internalAccountId;
    }

    public void setInternalAccountId(String internalAccountId) {
        this.internalAccountId = internalAccountId;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getSchemeType() {
        return schemeType;
    }

    public void setSchemeType(String schemeType) {
        this.schemeType = schemeType;
    }

    public String getSchemeCode() {
        return schemeCode;
    }

    public void setSchemeCode(String schemeCode) {
        this.schemeCode = schemeCode;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getBranchCode() {
        return branchCode;
    }

    public void setBranchCode(String branchCode) {
        this.branchCode = branchCode;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public LocalDate getOpenDate() {
        return openDate;
    }

    public void setOpenDate(LocalDate openDate) {
        this.openDate = openDate;
    }

    public LocalDate getLastTransactionDate() {
        return lastTransactionDate;
    }

    public void setLastTransactionDate(LocalDate lastTransactionDate) {
        this.lastTransactionDate = lastTransactionDate;
    }

    public BigDecimal getClearBalance() {
        return clearBalance;
    }

    public void setClearBalance(BigDecimal clearBalance) {
        this.clearBalance = clearBalance;
    }

    public BigDecimal getUnclearBalance() {
        return unclearBalance;
    }

    public void setUnclearBalance(BigDecimal unclearBalance) {
        this.unclearBalance = unclearBalance;
    }

    public BigDecimal getLienAmount() {
        return lienAmount;
    }

    public void setLienAmount(BigDecimal lienAmount) {
        this.lienAmount = lienAmount;
    }

    public BigDecimal getSanctionedLimit() {
        return sanctionedLimit;
    }

    public void setSanctionedLimit(BigDecimal sanctionedLimit) {
        this.sanctionedLimit = sanctionedLimit;
    }

    public BigDecimal getTotalDepositAmount() {
        return totalDepositAmount;
    }

    public void setTotalDepositAmount(BigDecimal totalDepositAmount) {
        this.totalDepositAmount = totalDepositAmount;
    }

    public BigDecimal getTotalWithdrawalAmount() {
        return totalWithdrawalAmount;
    }

    public void setTotalWithdrawalAmount(BigDecimal totalWithdrawalAmount) {
        this.totalWithdrawalAmount = totalWithdrawalAmount;
    }
}
