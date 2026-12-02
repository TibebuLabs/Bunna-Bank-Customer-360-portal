package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.CustomerAccountDto;
import et.bunnabank.customer360.dto.CustomerSearchResponse;
import et.bunnabank.customer360.dto.TransactionListResponse;
import et.bunnabank.customer360.service.CustomerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@PreAuthorize("hasAuthority('customer:view')")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/search")
    public CustomerSearchResponse search(@RequestParam("q") String query, Authentication authentication) {
        return customerService.search(query, authentication.getName());
    }

    @GetMapping("/transactions")
    public TransactionListResponse transactions(@RequestParam("accountNo") String accountNo,
                                                Authentication authentication) {
        return customerService.transactions(accountNo, authentication.getName());
    }

    @GetMapping("/{accountNo}")
    public CustomerAccountDto customer(@PathVariable String accountNo, Authentication authentication) {
        return customerService.getByAccountNo(accountNo, authentication.getName());
    }
}
