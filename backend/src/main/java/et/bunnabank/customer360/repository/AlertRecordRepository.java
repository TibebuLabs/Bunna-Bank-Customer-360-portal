package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.AlertRecord;
import et.bunnabank.customer360.domain.AlertSeverity;
import et.bunnabank.customer360.domain.AlertStatus;
import et.bunnabank.customer360.domain.ChannelEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AlertRecordRepository extends JpaRepository<AlertRecord, Long>, JpaSpecificationExecutor<AlertRecord> {

    Optional<AlertRecord> findByReference(String reference);

    Optional<AlertRecord> findTopByAccountNoAndRuleCodeAndEventTypeAndCreatedAtAfterOrderByCreatedAtDesc(
            String accountNo, String ruleCode, ChannelEventType eventType, LocalDateTime after);

    List<AlertRecord> findTop10ByOrderByCreatedAtDesc();

    long countByStatus(AlertStatus status);

    long countBySeverity(AlertSeverity severity);

    long countByCreatedAtAfter(LocalDateTime after);

    long countByCustomerNotifiedTrue();

    long countByOperationsNotifiedTrue();
}
