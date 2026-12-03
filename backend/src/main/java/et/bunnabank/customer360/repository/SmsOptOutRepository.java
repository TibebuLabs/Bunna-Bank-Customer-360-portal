package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.SmsOptOut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SmsOptOutRepository extends JpaRepository<SmsOptOut, Long> {

    Optional<SmsOptOut> findByPhone(String phone);

    boolean existsByPhoneAndActiveTrue(String phone);

    List<SmsOptOut> findAllByOrderByUpdatedAtDesc();
}
