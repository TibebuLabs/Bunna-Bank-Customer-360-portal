package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.SmsMessage;
import et.bunnabank.customer360.domain.SmsStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface SmsMessageRepository extends JpaRepository<SmsMessage, Long>, JpaSpecificationExecutor<SmsMessage> {

    List<SmsMessage> findTop100ByOrderByCreatedAtDesc();

    List<SmsMessage> findTop50ByToPhoneOrderByCreatedAtDesc(String toPhone);

    List<SmsMessage> findTop50ByToPhoneAndBranchCodeOrderByCreatedAtDesc(String toPhone, String branchCode);

    List<SmsMessage> findByBatchIdOrderByCreatedAtAsc(String batchId);

    List<SmsMessage> findTop100ByStatusInAndNextAttemptAtBeforeOrderByNextAttemptAtAsc(
            Collection<SmsStatus> statuses, LocalDateTime at);

    java.util.Optional<SmsMessage> findFirstByProviderMessageIdOrderByIdDesc(String providerMessageId);

    long countByStatus(SmsStatus status);

    long countByBranchCode(String branchCode);

    long countByBranchCodeAndStatus(String branchCode, SmsStatus status);

    long countByBatchId(String batchId);

    long countByCreatedAtAfter(LocalDateTime at);

    @Query("select coalesce(sum(m.cost), 0) from SmsMessage m")
    BigDecimal totalCost();

    @Query("select coalesce(sum(m.cost), 0) from SmsMessage m where m.branchCode = :branchCode")
    BigDecimal totalCostByBranchCode(@Param("branchCode") String branchCode);
}
