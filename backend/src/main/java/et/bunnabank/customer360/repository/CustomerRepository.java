package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Customer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByPhoneNo(String phoneNo);

    Optional<Customer> findByCustomerNo(String customerNo);

    @Query("""
            select distinct c from Customer c
            left join c.accounts a
            where lower(c.fullName) like lower(concat('%', :q, '%'))
               or lower(c.customerNo) like lower(concat('%', :q, '%'))
               or c.phoneNo like concat('%', :q, '%')
               or a.accountNo like concat('%', :q, '%')
            order by c.fullName
            """)
    List<Customer> search(@Param("q") String q, Pageable pageable);
}
