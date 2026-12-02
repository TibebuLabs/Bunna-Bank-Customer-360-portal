package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AccountStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNo(String accountNo);

    List<Account> findByCustomer_Id(Long customerId);

    @EntityGraph(attributePaths = "customer")
    @Query("select a from Account a order by a.branchCode asc, a.accountNo asc")
    List<Account> findAllWithCustomer();

    boolean existsByAccountNo(String accountNo);

    long countByAccountStatus(AccountStatus accountStatus);
}
