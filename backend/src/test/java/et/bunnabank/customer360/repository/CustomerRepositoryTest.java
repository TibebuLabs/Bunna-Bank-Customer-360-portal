package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void branchSearchFiltersBeforeApplyingTheResultLimit() {
        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            customers.add(customer("Customer " + String.format("%02d", i), "900" + i, "102"));
        }
        Customer inBranch = customer("Customer in branch 101", "999", "101");
        customers.add(inBranch);
        customerRepository.saveAll(customers);

        List<Customer> results = customerRepository.search("Customer", "101", PageRequest.of(0, 50));

        assertThat(results).extracting(Customer::getFullName)
                .containsExactly("Customer in branch 101");
    }

    private Customer customer(String name, String accountNo, String branchCode) {
        Customer customer = new Customer();
        customer.setCustomerNo("CUST-" + accountNo);
        customer.setFullName(name);

        Account account = new Account();
        account.setAccountNo(accountNo);
        account.setBranchCode(branchCode);
        customer.addAccount(account);
        return customer;
    }
}
