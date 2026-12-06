package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Customer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByPhoneNo(String phoneNo);

    Optional<Customer> findByCustomerNo(String customerNo);

    @Query("""
            select distinct c.phoneNo from Customer c
            join c.accounts a
            where a.branchCode = :branchCode and c.phoneNo is not null
            """)
    Set<String> findPhoneNumbersByAccountBranchCode(@Param("branchCode") String branchCode);

    @Query("""
            select distinct c from Customer c
            left join c.accounts a
            where (lower(c.fullName) like lower(concat('%', :q, '%'))
               or lower(c.customerNo) like lower(concat('%', :q, '%'))
               or c.phoneNo like concat('%', :q, '%')
               or a.accountNo like concat('%', :q, '%'))
            and (:branchCode is null or a.branchCode = :branchCode)
            order by c.fullName
            """)
    List<Customer> search(@Param("q") String q, @Param("branchCode") String branchCode, Pageable pageable);
}
