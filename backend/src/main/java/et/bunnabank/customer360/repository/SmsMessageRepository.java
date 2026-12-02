package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.SmsMessage;
import et.bunnabank.customer360.domain.SmsStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface SmsMessageRepository extends JpaRepository<SmsMessage, Long> {

    List<SmsMessage> findTop100ByOrderByCreatedAtDesc();

    List<SmsMessage> findTop50ByToPhoneOrderByCreatedAtDesc(String toPhone);

    long countByStatus(SmsStatus status);

    @Query("select coalesce(sum(m.cost), 0) from SmsMessage m")
    BigDecimal totalCost();
}
