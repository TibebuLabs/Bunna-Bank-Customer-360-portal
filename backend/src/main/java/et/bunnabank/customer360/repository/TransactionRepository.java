package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccount_AccountNoOrderByTxnDateDesc(String accountNo, Pageable pageable);

    List<Transaction> findByStatusAndTxnDateAfterOrderByTxnDateDesc(String status, LocalDateTime after);

    @Query("""
            select t from Transaction t
            where t.txnDate >= :from and t.txnDate <= :to
            order by t.txnDate asc
            """)
    List<Transaction> findForReport(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select t from Transaction t
            join t.account a
            where t.txnDate >= :from and t.txnDate <= :to
              and a.branchCode = :branchCode
            order by t.txnDate asc
            """)
    List<Transaction> findForReportByBranch(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("branchCode") String branchCode
    );
}
