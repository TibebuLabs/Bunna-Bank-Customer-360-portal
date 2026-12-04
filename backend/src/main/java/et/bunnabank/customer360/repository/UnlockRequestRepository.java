package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.UnlockRequest;
import et.bunnabank.customer360.domain.UnlockStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface UnlockRequestRepository extends JpaRepository<UnlockRequest, Long> {

    List<UnlockRequest> findAllByOrderByCreatedAtDesc();

    List<UnlockRequest> findByStatusOrderByCreatedAtAsc(UnlockStatus status);

    List<UnlockRequest> findByRequestedByOrderByCreatedAtDesc(String requestedBy);

    List<UnlockRequest> findByBranchCodeOrderByCreatedAtDesc(String branchCode);

    List<UnlockRequest> findByBranchCodeAndStatusOrderByCreatedAtAsc(String branchCode, UnlockStatus status);

    boolean existsByAccountNoAndStatusIn(String accountNo, Collection<UnlockStatus> statuses);

    long countByStatus(UnlockStatus status);

    long countByBranchCode(String branchCode);

    long countByBranchCodeAndStatus(String branchCode, UnlockStatus status);
}
