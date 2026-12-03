package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.SmsEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SmsEventRepository extends JpaRepository<SmsEvent, Long> {

    List<SmsEvent> findByMessageIdOrderByOccurredAtAscIdAsc(Long messageId);

    long countByMessageId(Long messageId);
}
