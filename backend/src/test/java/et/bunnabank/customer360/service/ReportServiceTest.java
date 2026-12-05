package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Permission;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.domain.Transaction;
import et.bunnabank.customer360.dto.DailyTransactionSummaryDto;
import et.bunnabank.customer360.dto.ReportSummaryDto;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.repository.TransactionRepository;
import et.bunnabank.customer360.security.AccessService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    @Test
    void dailyTransactionsUseTheCallersBranchAndSummarizeFailures() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        BranchRepository branchRepository = mock(BranchRepository.class);
        AppUserRepository userRepository = mock(AppUserRepository.class);
        AccessService accessService = mock(AccessService.class);
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        ReportService service = new ReportService(
                accountRepository, branchRepository, userRepository, accessService, transactionRepository
        );

        AppUser manager = new AppUser();
        manager.setUsername("manager");
        manager.setRole(Role.BRANCH_MANAGER);
        manager.setBranchCode("101");
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));
        when(accessService.scopeBranch(manager)).thenReturn("101");
        when(branchRepository.findAllByOrderByRegionAscNameAsc()).thenReturn(List.of());
        when(accountRepository.findAllWithCustomer()).thenReturn(List.of());

        LocalDate today = LocalDate.now();
        Transaction successful = transaction(today.atTime(9, 0), "SUCCESS", "100.00");
        Transaction failed = transaction(today.atTime(10, 0), "FAILED", "25.50");
        when(transactionRepository.findForReportByBranch(any(), any(), eq("101")))
                .thenReturn(List.of(successful, failed));

        ReportSummaryDto summary = service.summary("manager");

        assertEquals(7, summary.dailyTransactions().size());
        DailyTransactionSummaryDto todaySummary = summary.dailyTransactions().get(6);
        assertEquals(today, todaySummary.date());
        assertEquals(2, todaySummary.transactionCount());
        assertEquals(new BigDecimal("125.50"), todaySummary.transactionAmount());
        assertEquals(1, todaySummary.failedCount());
        assertEquals(new BigDecimal("25.50"), todaySummary.failedAmount());
        verify(transactionRepository).findForReportByBranch(
                eq(today.minusDays(6).atStartOfDay()), any(LocalDateTime.class), eq("101")
        );
        verify(transactionRepository, never()).findForReport(any(), any());
    }

    @Test
    void branchEmployeesCanUnlockButCannotManageOrResetOtherCbsAccess() {
        for (Role role : List.of(Role.OFFICER, Role.TELLER, Role.BRANCH_MANAGER)) {
            assertTrue(role.getPermissions().contains(Permission.CBS_USER_VIEW));
            assertTrue(role.getPermissions().contains(Permission.CBS_USER_UNLOCK));
        }
        assertFalse(Role.OFFICER.getPermissions().contains(Permission.CBS_USER_MANAGE));
        assertFalse(Role.TELLER.getPermissions().contains(Permission.ERP_PASSWORD_RESET));
        assertFalse(Role.BRANCH_MANAGER.getPermissions().contains(Permission.USER_MANAGE));
        assertFalse(Role.BRANCH_MANAGER.getPermissions().contains(Permission.AUDIT_VIEW));
        assertEquals(Permission.values().length, Role.IT_ADMIN.getPermissions().size());
    }

    private Transaction transaction(LocalDateTime date, String status, String amount) {
        Transaction transaction = new Transaction();
        transaction.setTxnDate(date);
        transaction.setStatus(status);
        transaction.setAmount(new BigDecimal(amount));
        return transaction;
    }
}
