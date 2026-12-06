package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop200ByOrderByCreatedAtDesc();

    List<AuditLog> findTop200ByBranchCodeOrderByCreatedAtDesc(String branchCode);

    List<AuditLog> findTop100ByActorUsernameOrderByCreatedAtDesc(String actorUsername);
}
