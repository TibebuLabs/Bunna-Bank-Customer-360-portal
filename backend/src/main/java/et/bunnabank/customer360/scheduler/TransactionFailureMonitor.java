package et.bunnabank.customer360.scheduler;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.Transaction;
import et.bunnabank.customer360.dto.ChannelIngestRequest;
import et.bunnabank.customer360.repository.ChannelEventRepository;
import et.bunnabank.customer360.repository.TransactionRepository;
import et.bunnabank.customer360.service.ChannelAlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Safety net for channels that write a failed transaction to core banking but
 * never call the alert webhook. The monitor converts each failed transaction
 * into the same ChannelEvent envelope, so downstream rule matching and
 * notifications are identical. Idempotency is guaranteed by the transaction
 * reference check.
 */
@Component
public class TransactionFailureMonitor {

    private static final Logger log = LoggerFactory.getLogger(TransactionFailureMonitor.class);

    private final TransactionRepository transactionRepository;
    private final ChannelEventRepository eventRepository;
    private final ChannelAlertService alertService;

    private final boolean enabled;
    private final int lookbackHours;

    public TransactionFailureMonitor(
            TransactionRepository transactionRepository,
            ChannelEventRepository eventRepository,
            ChannelAlertService alertService,
            @Value("${app.alerts.monitor-enabled:true}") boolean enabled,
            @Value("${app.alerts.monitor-lookback-hours:720}") int lookbackHours
    ) {
        this.transactionRepository = transactionRepository;
        this.eventRepository = eventRepository;
        this.alertService = alertService;
        this.enabled = enabled;
        this.lookbackHours = Math.max(1, lookbackHours);
    }

    @Scheduled(initialDelayString = "${app.alerts.monitor-initial-delay-ms:20000}",
            fixedDelayString = "${app.alerts.monitor-interval-ms:60000}")
    @Transactional
    public void scanFailedTransactions() {
        if (!enabled) return;
        List<Transaction> failed = transactionRepository.findByStatusAndTxnDateAfterOrderByTxnDateDesc(
                "FAILED", LocalDateTime.now().minusHours(lookbackHours));
        int created = 0;
        for (Transaction transaction : failed) {
            String reference = transaction.getExternalRef() != null && !transaction.getExternalRef().isBlank()
                    ? transaction.getExternalRef()
                    : "TXN-" + transaction.getId();
            if (eventRepository.existsByTxnRef(reference)) continue;

            Account account = transaction.getAccount();
            Customer customer = account != null ? account.getCustomer() : null;
            ChannelIngestRequest request = new ChannelIngestRequest(
                    reference,
                    transaction.getChannel() != null ? transaction.getChannel() : "SYSTEM",
                    "TXN_FAILED",
                    account != null ? account.getAccountNo() : null,
                    customer != null ? customer.getCustomerNo() : null,
                    customer != null ? customer.getPhoneNo() : null,
                    account != null ? account.getBranchCode() : null,
                    transaction.getAmount(),
                    "ETB",
                    reference,
                    transaction.getErrorCode() != null ? transaction.getErrorCode() : "TXN_DECLINED",
                    transaction.getErrorMessage() != null
                            ? transaction.getErrorMessage()
                            : transaction.getDescription(),
                    "TRANSACTION_MONITOR",
                    null,
                    transaction.getTxnDate(),
                    "MONITOR-" + transaction.getId(),
                    null,
                    null
            );
            try {
                alertService.ingest(request, "transaction-monitor");
                created++;
            } catch (Exception ex) {
                log.warn("Could not ingest failed transaction {}: {}", reference, ex.getMessage());
            }
        }
        if (created > 0) {
            log.info("Transaction monitor converted {} failed transaction(s) into channel events", created);
        }
    }
}
