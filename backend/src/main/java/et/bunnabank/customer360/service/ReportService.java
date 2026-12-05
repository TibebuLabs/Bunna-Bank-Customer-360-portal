package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AccountStatus;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Branch;
import et.bunnabank.customer360.dto.BranchSummaryDto;
import et.bunnabank.customer360.dto.DailyTransactionSummaryDto;
import et.bunnabank.customer360.dto.DistrictSummaryDto;
import et.bunnabank.customer360.dto.ReportSummaryDto;
import et.bunnabank.customer360.domain.Transaction;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.repository.TransactionRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Builds bank, district, and branch level summaries from the live account data.
 * Branch-bound users only see the accounts they are allowed to access.
 */
@Service
public class ReportService {

    private final AccountRepository accountRepository;
    private final BranchRepository branchRepository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;
    private final TransactionRepository transactionRepository;

    public ReportService(
            AccountRepository accountRepository,
            BranchRepository branchRepository,
            AppUserRepository userRepository,
            AccessService accessService,
            TransactionRepository transactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public ReportSummaryDto summary(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));

        String scopeBranch = accessService.scopeBranch(user);
        List<Branch> allBranches = branchRepository.findAllByOrderByRegionAscNameAsc().stream()
                .filter(branch -> scopeBranch == null
                        || scopeBranch.equals(String.valueOf(branch.getSolId())))
                .toList();
        Map<String, Branch> branchBySol = new HashMap<>();
        for (Branch branch : allBranches) {
            branchBySol.put(String.valueOf(branch.getSolId()), branch);
        }

        List<Account> accounts = accountRepository.findAllWithCustomer().stream()
                .filter(account -> accessService.canAccess(user, account))
                .toList();

        Map<String, List<Account>> byBranch = new LinkedHashMap<>();
        for (Account account : accounts) {
            String key = account.getBranchCode() == null ? "" : account.getBranchCode();
            byBranch.computeIfAbsent(key, k -> new ArrayList<>()).add(account);
        }

        List<BranchSummaryDto> branchSummaries = new ArrayList<>();
        Map<String, DistrictAccumulator> districtAccumulators = new TreeMap<>();

        for (Branch branch : allBranches) {
            List<Account> branchAccounts = byBranch.getOrDefault(String.valueOf(branch.getSolId()), List.of());
            branchSummaries.add(toBranchSummary(branch, branchAccounts));
            districtAccumulators
                    .computeIfAbsent(districtOf(branch), key -> new DistrictAccumulator(key, 0))
                    .add(branchAccounts, 1);
        }

        // Accounts pointing at a branch that is not in the branch master.
        List<Account> unassigned = new ArrayList<>();
        Set<String> knownSols = branchBySol.keySet();
        for (Map.Entry<String, List<Account>> entry : byBranch.entrySet()) {
            if (!knownSols.contains(entry.getKey())) {
                unassigned.addAll(entry.getValue());
            }
        }
        if (!unassigned.isEmpty()) {
            BranchSummaryDto orphan = new BranchSummaryDto(
                    null, "UNASSIGNED", "Unassigned", null, "Unknown", "Unknown",
                    unassigned.size(),
                    countByStatus(unassigned, AccountStatus.ACTIVE),
                    countByStatus(unassigned, AccountStatus.FROZEN),
                    countByStatus(unassigned, AccountStatus.DORMANT),
                    countByStatus(unassigned, AccountStatus.CLOSED),
                    countLien(unassigned),
                    sumBalances(unassigned)
            );
            branchSummaries.add(orphan);
            districtAccumulators
                    .computeIfAbsent("Unknown", key -> new DistrictAccumulator(key, 0))
                    .add(unassigned, 0);
        }

        branchSummaries.sort(Comparator
                .comparing(BranchSummaryDto::district, Comparator.nullsLast(String::compareTo))
                .thenComparing(BranchSummaryDto::name, Comparator.nullsLast(String::compareTo)));

        List<DistrictSummaryDto> districts = districtAccumulators.values().stream()
                .map(DistrictAccumulator::toDto)
                .toList();
        List<DailyTransactionSummaryDto> dailyTransactions = dailyTransactions(scopeBranch);

        long totalCustomers = accounts.stream()
                .map(account -> account.getCustomer().getId())
                .distinct()
                .count();

        return new ReportSummaryDto(
                totalCustomers,
                accounts.size(),
                allBranches.size(),
                districts.size(),
                countByStatus(accounts, AccountStatus.ACTIVE),
                accounts.size() - countByStatus(accounts, AccountStatus.ACTIVE),
                countByStatus(accounts, AccountStatus.FROZEN),
                countByStatus(accounts, AccountStatus.DORMANT),
                countByStatus(accounts, AccountStatus.CLOSED),
                countLien(accounts),
                sumBalances(accounts),
                districts,
                branchSummaries,
                dailyTransactions
        );
    }

    private List<DailyTransactionSummaryDto> dailyTransactions(String scopeBranch) {
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.minusDays(6);
        LocalDateTime from = firstDay.atStartOfDay();
        LocalDateTime to = LocalDateTime.now();
        List<Transaction> transactions = scopeBranch == null
                ? transactionRepository.findForReport(from, to)
                : transactionRepository.findForReportByBranch(from, to, scopeBranch);

        Map<LocalDate, DailyTransactionAccumulator> totals = new HashMap<>();
        for (Transaction transaction : transactions) {
            LocalDate date = transaction.getTxnDate().toLocalDate();
            DailyTransactionAccumulator total = totals.computeIfAbsent(date, ignored -> new DailyTransactionAccumulator());
            total.add(transaction);
        }

        List<DailyTransactionSummaryDto> daily = new ArrayList<>(7);
        for (int day = 0; day < 7; day++) {
            LocalDate date = firstDay.plusDays(day);
            DailyTransactionAccumulator total = totals.getOrDefault(date, new DailyTransactionAccumulator());
            daily.add(new DailyTransactionSummaryDto(
                    date, total.count, total.amount, total.failedCount, total.failedAmount
            ));
        }
        return daily;
    }

    private static final class DailyTransactionAccumulator {
        private long count;
        private BigDecimal amount = BigDecimal.ZERO;
        private long failedCount;
        private BigDecimal failedAmount = BigDecimal.ZERO;

        private void add(Transaction transaction) {
            BigDecimal transactionAmount = transaction.getAmount() == null
                    ? BigDecimal.ZERO
                    : transaction.getAmount();
            count++;
            amount = amount.add(transactionAmount);
            if (isFailure(transaction.getStatus())) {
                failedCount++;
                failedAmount = failedAmount.add(transactionAmount);
            }
        }

        private static boolean isFailure(String status) {
            return status != null && switch (status.trim().toUpperCase(java.util.Locale.ROOT)) {
                case "FAILED", "FAILURE", "DECLINED", "REJECTED", "ERROR", "TIMEOUT" -> true;
                default -> false;
            };
        }
    }

    private BranchSummaryDto toBranchSummary(Branch branch, List<Account> branchAccounts) {
        return new BranchSummaryDto(
                branch.getSolId(),
                branch.getCode(),
                branch.getName(),
                branch.getAmharicName(),
                districtOf(branch),
                branch.getRegion(),
                branchAccounts.size(),
                countByStatus(branchAccounts, AccountStatus.ACTIVE),
                countByStatus(branchAccounts, AccountStatus.FROZEN),
                countByStatus(branchAccounts, AccountStatus.DORMANT),
                countByStatus(branchAccounts, AccountStatus.CLOSED),
                countLien(branchAccounts),
                sumBalances(branchAccounts)
        );
    }

    private String districtOf(Branch branch) {
        return branch.getDistrict() == null || branch.getDistrict().isBlank()
                ? "Unknown"
                : branch.getDistrict();
    }

    private long countByStatus(List<Account> accounts, AccountStatus status) {
        return accounts.stream()
                .filter(account -> account.getAccountStatus() == status)
                .count();
    }

    private long countLien(List<Account> accounts) {
        return accounts.stream()
                .filter(account -> {
                    BigDecimal lien = account.getLienAmount();
                    return lien != null && lien.compareTo(BigDecimal.ZERO) > 0;
                })
                .count();
    }

    private BigDecimal sumBalances(List<Account> accounts) {
        return accounts.stream()
                .map(Account::getClearBalance)
                .filter(balance -> balance != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static final class DistrictAccumulator {
        private final String district;
        private long branches;
        private long total;
        private long active;
        private long frozen;
        private long dormant;
        private long closed;
        private long lien;
        private BigDecimal totalBalance = BigDecimal.ZERO;

        private DistrictAccumulator(String district, long branches) {
            this.district = district;
            this.branches = branches;
        }

        private void add(List<Account> accounts, long branchCount) {
            branches += branchCount;
            total += accounts.size();
            active += accounts.stream().filter(a -> a.getAccountStatus() == AccountStatus.ACTIVE).count();
            frozen += accounts.stream().filter(a -> a.getAccountStatus() == AccountStatus.FROZEN).count();
            dormant += accounts.stream().filter(a -> a.getAccountStatus() == AccountStatus.DORMANT).count();
            closed += accounts.stream().filter(a -> a.getAccountStatus() == AccountStatus.CLOSED).count();
            lien += accounts.stream()
                    .filter(a -> a.getLienAmount() != null && a.getLienAmount().compareTo(BigDecimal.ZERO) > 0)
                    .count();
            for (Account account : accounts) {
                if (account.getClearBalance() != null) {
                    totalBalance = totalBalance.add(account.getClearBalance());
                }
            }
        }

        private DistrictSummaryDto toDto() {
            return new DistrictSummaryDto(district, branches, total, active, frozen, dormant, closed, lien, totalBalance);
        }
    }
}
