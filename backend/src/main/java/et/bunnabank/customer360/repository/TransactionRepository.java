package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccount_AccountNoOrderByTxnDateDesc(String accountNo, Pageable pageable);

    List<Transaction> findByStatusAndTxnDateAfterOrderByTxnDateDesc(String status, LocalDateTime after);
}
