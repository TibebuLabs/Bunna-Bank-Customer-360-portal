package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AlertRecord;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.ChannelEvent;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.ChannelIngestRequest;
import et.bunnabank.customer360.dto.SendSmsRequest;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AlertRecordRepository;
import et.bunnabank.customer360.repository.AlertRuleRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.AuditLogRepository;
import et.bunnabank.customer360.repository.ChannelEventRepository;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.CustomerRepository;
import et.bunnabank.customer360.repository.SmsEventRepository;
import et.bunnabank.customer360.repository.SmsMessageRepository;
import et.bunnabank.customer360.repository.SmsOptOutRepository;
import et.bunnabank.customer360.repository.SmsTemplateRepository;
import et.bunnabank.customer360.security.AccessService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BranchScopeServiceTest {

    @Test
    void branchStaffCannotSendSmsToAnotherBranchCustomer() {
        AppUserRepository userRepository = mock(AppUserRepository.class);
        CustomerRepository customerRepository = mock(CustomerRepository.class);
        AppUser officer = user("officer", Role.OFFICER, "101");
        Customer customer = new Customer();
        Account account = new Account();
        account.setBranchCode("102");
        customer.addAccount(account);

        when(userRepository.findByUsername("officer")).thenReturn(Optional.of(officer));
        when(customerRepository.findByPhoneNo("0911234567")).thenReturn(Optional.of(customer));

        SmsService service = new SmsService(
                mock(SmsMessageRepository.class),
                mock(SmsTemplateRepository.class),
                mock(SmsEventRepository.class),
                mock(SmsOptOutRepository.class),
                customerRepository,
                userRepository,
                new AccessService(),
                mock(AuditService.class),
                new BigDecimal("0.35"),
                "inbound-token",
                "callback-token",
                "DEMO",
                3,
                2,
                true
        );

        assertThatThrownBy(() -> service.send("officer", new SendSmsRequest(
                "0911234567", null, "Account notice", "SERVICE", null, null, "NORMAL", null, "EN")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void staffCannotUseTheSmsConsoleToSendOtpMessages() {
        AppUserRepository userRepository = mock(AppUserRepository.class);
        CustomerRepository customerRepository = mock(CustomerRepository.class);
        AppUser officer = user("officer", Role.OFFICER, "101");
        Customer customer = new Customer();
        Account account = new Account();
        account.setBranchCode("101");
        customer.addAccount(account);

        when(userRepository.findByUsername("officer")).thenReturn(Optional.of(officer));
        when(customerRepository.findByPhoneNo("0911234567")).thenReturn(Optional.of(customer));

        SmsMessageRepository messageRepository = mock(SmsMessageRepository.class);
        SmsService service = new SmsService(
                messageRepository,
                mock(SmsTemplateRepository.class),
                mock(SmsEventRepository.class),
                mock(SmsOptOutRepository.class),
                customerRepository,
                userRepository,
                new AccessService(),
                mock(AuditService.class),
                new BigDecimal("0.35"),
                "inbound-token",
                "callback-token",
                "DEMO",
                3,
                2,
                true
        );

        assertThatThrownBy(() -> service.send("officer", new SendSmsRequest(
                "0911234567", null, "Your code is 123456", "OTP", null, null, "NORMAL", null, "EN")))
                .isInstanceOf(ApiException.class);
        verify(messageRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void branchStaffCannotChangeAnotherBranchesAlert() {
        AppUserRepository userRepository = mock(AppUserRepository.class);
        AlertRecordRepository alertRepository = mock(AlertRecordRepository.class);
        AppUser manager = user("manager", Role.BRANCH_MANAGER, "101");
        AlertRecord alert = new AlertRecord();
        alert.setBranchCode("102");

        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));
        when(alertRepository.findById(1L)).thenReturn(Optional.of(alert));

        ChannelAlertService service = new ChannelAlertService(
                mock(ChannelEventRepository.class),
                mock(AlertRuleRepository.class),
                alertRepository,
                mock(AccountRepository.class),
                userRepository,
                mock(CustomerRepository.class),
                mock(SmsService.class),
                mock(AuditService.class),
                new AccessService(),
                "webhook-token",
                "0911000001"
        );

        assertThatThrownBy(() -> service.resolve(1L, "resolved", "manager"))
                .isInstanceOf(ApiException.class);
        verify(alertRepository, never()).save(alert);
    }

    @Test
    void branchStaffCannotReceiveDuplicateResponseForAnotherBranchesEvent() {
        AppUserRepository userRepository = mock(AppUserRepository.class);
        ChannelEventRepository eventRepository = mock(ChannelEventRepository.class);
        AppUser manager = user("manager", Role.BRANCH_MANAGER, "101");
        ChannelEvent previousEvent = new ChannelEvent();
        previousEvent.setBranchCode("102");

        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));
        when(eventRepository.findByDedupeKey("ATM|TXN_FAILED|TXN|TXN-1")).thenReturn(Optional.of(previousEvent));

        ChannelAlertService service = new ChannelAlertService(
                eventRepository,
                mock(AlertRuleRepository.class),
                mock(AlertRecordRepository.class),
                mock(AccountRepository.class),
                userRepository,
                mock(CustomerRepository.class),
                mock(SmsService.class),
                mock(AuditService.class),
                new AccessService(),
                "webhook-token",
                "0911000001"
        );

        ChannelIngestRequest request = new ChannelIngestRequest(
                null, "ATM", "TXN_FAILED", null, null, null, null, null, null,
                "TXN-1", null, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.ingest(request, "manager"))
                .isInstanceOf(ApiException.class);
        verify(eventRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void branchAuditQueryDoesNotUseTheBankWideHistory() {
        AppUserRepository userRepository = mock(AppUserRepository.class);
        AuditLogRepository auditRepository = mock(AuditLogRepository.class);
        AppUser manager = user("manager", Role.BRANCH_MANAGER, "101");
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));

        AuditService service = new AuditService(auditRepository, userRepository, new AccessService());
        service.recent("manager");

        verify(auditRepository).findTop200ByBranchCodeOrderByCreatedAtDesc("101");
        verify(auditRepository, never()).findTop200ByOrderByCreatedAtDesc();
    }

    private AppUser user(String username, Role role, String branchCode) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setRole(role);
        user.setBranchCode(branchCode);
        return user;
    }
}
