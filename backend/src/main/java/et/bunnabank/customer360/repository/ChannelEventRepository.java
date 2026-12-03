package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.ChannelEvent;
import et.bunnabank.customer360.domain.ChannelEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ChannelEventRepository extends JpaRepository<ChannelEvent, Long>, JpaSpecificationExecutor<ChannelEvent> {

    Optional<ChannelEvent> findByDedupeKey(String dedupeKey);

    Optional<ChannelEvent> findByEventRef(String eventRef);

    boolean existsByTxnRef(String txnRef);

    long countByStatus(ChannelEventStatus status);
}
