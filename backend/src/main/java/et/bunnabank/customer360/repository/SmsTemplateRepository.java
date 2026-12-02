package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.SmsTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SmsTemplateRepository extends JpaRepository<SmsTemplate, Long> {

    Optional<SmsTemplate> findByCode(String code);

    List<SmsTemplate> findByActiveTrueOrderByNameAsc();
}
