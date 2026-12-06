package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.Transaction;
import et.bunnabank.customer360.dto.CustomerAccountDto;
import et.bunnabank.customer360.dto.CustomerSearchResponse;
import et.bunnabank.customer360.dto.TransactionDto;
import et.bunnabank.customer360.dto.TransactionListResponse;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.CustomerRepository;
import et.bunnabank.customer360.repository.TransactionRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class CustomerService {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("M/d/yyyy");

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;

    public CustomerService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            AppUserRepository userRepository,
            AccessService accessService
    ) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
    }

    @Transactional(readOnly = true)
    public CustomerSearchResponse search(String query, String username) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Search query must be at least 2 characters");
        }

        AppUser user = requireUser(username);
        List<Customer> customers = customerRepository.search(
                q, accessService.scopeBranch(user), PageRequest.of(0, 50));
        List<CustomerAccountDto> results = new ArrayList<>();

        for (Customer customer : customers) {
            for (Account account : customer.getAccounts()) {
                if (accessService.canAccess(user, account)) {
                    results.add(toDto(customer, account));
                }
            }
        }

        return new CustomerSearchResponse(results, results.size());
    }

    @Transactional(readOnly = true)
    public CustomerAccountDto getByAccountNo(String accountNo, String username) {
        AppUser user = requireUser(username);
        Account account = accountRepository.findByAccountNo(accountNo.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer not found"));
        accessService.assertCanAccess(user, account);
        return toDto(account.getCustomer(), account);
    }

    @Transactional(readOnly = true)
    public TransactionListResponse transactions(String accountNo, String username) {
        if (accountNo == null || accountNo.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Account number is required");
        }

        AppUser user = requireUser(username);
        Account account = accountRepository.findByAccountNo(accountNo.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        accessService.assertCanAccess(user, account);

        List<Transaction> transactions = transactionRepository
                .findByAccount_AccountNoOrderByTxnDateDesc(accountNo.trim(), PageRequest.of(0, 50));

        List<TransactionDto> dtos = transactions.stream().map(this::toDto).toList();
        return new TransactionListResponse(dtos, dtos.size());
    }

    private CustomerAccountDto toDto(Customer customer, Account account) {
        return new CustomerAccountDto(
                customer.getCustomerNo(),
                customer.getFullName(),
                customer.getShortName(),
                account.getAccountNo(),
                account.getInternalAccountId(),
                customer.getPhoneNo(),
                customer.getEmail(),
                customer.getAddress(),
                customer.getNationalId(),
                account.getSchemeType(),
                account.getSchemeCode(),
                account.getCurrency(),
                account.getBranchCode(),
                account.getAccountStatus().getCode(),
                formatDate(account.getOpenDate()),
                formatDate(account.getLastTransactionDate()),
                account.getClearBalance(),
                account.getUnclearBalance(),
                account.getLienAmount(),
                account.getSanctionedLimit(),
                account.getTotalWithdrawalAmount(),
                account.getTotalDepositAmount(),
                customer.getConstitution(),
                customer.getLanguage()
        );
    }

    private TransactionDto toDto(Transaction txn) {
        String type = txn.getTxnType().name();
        return new TransactionDto(
                txn.getId(),
                txn.getTxnDate(),
                txn.getTxnDate(),
                type,
                type,
                txn.getAmount(),
                txn.getAmount(),
                txn.getDescription(),
                txn.getDescription(),
                txn.getChannel(),
                txn.getStatus()
        );
    }

    private String formatDate(LocalDate date) {
        return date == null ? null : DISPLAY_DATE.format(date);
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
