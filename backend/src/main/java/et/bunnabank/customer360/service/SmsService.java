package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.SmsCategory;
import et.bunnabank.customer360.domain.SmsMessage;
import et.bunnabank.customer360.domain.SmsStatus;
import et.bunnabank.customer360.domain.SmsTemplate;
import et.bunnabank.customer360.dto.CreateSmsTemplateRequest;
import et.bunnabank.customer360.dto.InboundSmsRequest;
import et.bunnabank.customer360.dto.InboundSmsResponse;
import et.bunnabank.customer360.dto.SendSmsRequest;
import et.bunnabank.customer360.dto.SmsMessageDto;
import et.bunnabank.customer360.dto.SmsStatsDto;
import et.bunnabank.customer360.dto.SmsTemplateDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.CustomerRepository;
import et.bunnabank.customer360.repository.SmsMessageRepository;
import et.bunnabank.customer360.repository.SmsTemplateRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class SmsService {

    private final SmsMessageRepository messageRepository;
    private final SmsTemplateRepository templateRepository;
    private final CustomerRepository customerRepository;
    private final AuditService auditService;
    private final BigDecimal costPerSegment;
    private final String inboundToken;

    public SmsService(
            SmsMessageRepository messageRepository,
            SmsTemplateRepository templateRepository,
            CustomerRepository customerRepository,
            AuditService auditService,
            @Value("${app.sms.default-cost-per-segment:0.35}") BigDecimal costPerSegment,
            @Value("${app.sms.inbound-token:demo-inbound-token}") String inboundToken
    ) {
        this.messageRepository = messageRepository;
        this.templateRepository = templateRepository;
        this.customerRepository = customerRepository;
        this.auditService = auditService;
        this.costPerSegment = costPerSegment;
        this.inboundToken = inboundToken;
    }

    @Transactional(readOnly = true)
    public List<SmsTemplateDto> templates() {
        return templateRepository.findByActiveTrueOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public SmsTemplateDto createTemplate(CreateSmsTemplateRequest request, String actor) {
        if (templateRepository.findByCode(request.code().trim().toUpperCase()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "A template with this code already exists");
        }
        SmsTemplate template = new SmsTemplate();
        template.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        template.setName(request.name().trim());
        template.setBodyEn(request.bodyEn().trim());
        template.setBodyAm(request.bodyAm());
        template.setCategory(parseCategory(request.category()));
        template.setActive(true);
        templateRepository.save(template);
        auditService.log(actor, "SMS_TEMPLATE_CREATE", "SmsTemplate", String.valueOf(template.getId()), template.getCode());
        return toDto(template);
    }

    @Transactional
    public SmsMessageDto send(String username, SendSmsRequest request) {
        String body = request.message();
        String templateCode = null;
        SmsCategory category = parseCategory(request.category());

        if (request.templateCode() != null && !request.templateCode().isBlank()) {
            SmsTemplate template = templateRepository.findByCode(request.templateCode().trim().toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SMS template not found"));
            templateCode = template.getCode();
            if (body == null || body.isBlank()) body = template.getBodyEn();
            if (request.category() == null || request.category().isBlank()) category = template.getCategory();
        }

        if (body == null || body.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message body or a template is required");
        }

        int segments = segments(body);
        BigDecimal cost = costPerSegment.multiply(BigDecimal.valueOf(segments));

        SmsMessage message = new SmsMessage();
        message.setTemplateCode(templateCode);
        message.setToPhone(normalizePhone(request.toPhone()));
        message.setBody(body.trim());
        message.setCategory(category);
        message.setStatus(SmsStatus.SENT);
        message.setProvider("DEMO");
        message.setProviderMessageId("DEMO-" + System.currentTimeMillis());
        message.setSegments(segments);
        message.setCost(cost);
        message.setRelatedType(trimToNull(request.relatedType()));
        message.setRelatedId(trimToNull(request.relatedId()));
        message.setRequestedBy(username);
        message.setSentAt(LocalDateTime.now());
        messageRepository.save(message);

        auditService.log(username, "SMS_SEND", "SmsMessage", String.valueOf(message.getId()), message.getToPhone());
        return toDto(message);
    }

    @Transactional(readOnly = true)
    public List<SmsMessageDto> messages() {
        return messageRepository.findTop100ByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SmsMessageDto> messagesForPhone(String phone) {
        return messageRepository.findTop50ByToPhoneOrderByCreatedAtDesc(normalizePhone(phone))
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SmsStatsDto stats() {
        return new SmsStatsDto(
                messageRepository.count(),
                messageRepository.countByStatus(SmsStatus.QUEUED),
                messageRepository.countByStatus(SmsStatus.SENT),
                messageRepository.countByStatus(SmsStatus.DELIVERED),
                messageRepository.countByStatus(SmsStatus.FAILED),
                messageRepository.totalCost()
        );
    }

    @Transactional
    public InboundSmsResponse inbound(String token, InboundSmsRequest request) {
        if (token == null || !token.equals(inboundToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid inbound SMS token");
        }

        String from = normalizePhone(request.from());
        String text = request.text().trim();
        String command = text.toUpperCase(Locale.ROOT);
        String reply;

        Optional<Customer> customer = customerRepository.findByPhoneNo(from);
        if (command.startsWith("BAL")) {
            reply = customer.map(this::balanceReply)
                    .orElse("Bunna Bank: no account is linked to this phone number.");
        } else if (command.startsWith("STOP")) {
            reply = "Bunna Bank: you have been unsubscribed from SMS alerts.";
        } else if (command.startsWith("HELP")) {
            reply = "Bunna Bank SMS: reply BAL for your balance, STOP to opt out, HELP for this menu.";
        } else {
            reply = "Bunna Bank: thank you for your message. Reply BAL for balance or HELP for help.";
        }

        SmsMessage message = new SmsMessage();
        message.setToPhone(from);
        message.setBody(reply);
        message.setCategory(SmsCategory.SERVICE);
        message.setStatus(SmsStatus.SENT);
        message.setProvider("INBOUND");
        message.setRequestedBy("sms-gateway");
        message.setSentAt(LocalDateTime.now());
        messageRepository.save(message);

        return new InboundSmsResponse(reply);
    }

    private String balanceReply(Customer customer) {
        StringBuilder builder = new StringBuilder("Bunna Bank: ");
        builder.append(customer.getShortName() != null ? customer.getShortName() : customer.getFullName());
        List<Account> accounts = customer.getAccounts();
        if (accounts.isEmpty()) {
            return builder.append(" no account found.").toString();
        }
        for (Account account : accounts) {
            builder.append(" acct ").append(mask(account.getAccountNo()))
                    .append(" balance ETB ").append(account.getClearBalance()).append(";");
        }
        return builder.toString();
    }

    private SmsMessageDto toDto(SmsMessage message) {
        return new SmsMessageDto(
                message.getId(),
                message.getTemplateCode(),
                message.getToPhone(),
                message.getBody(),
                message.getCategory().name(),
                message.getStatus().name(),
                message.getProvider(),
                message.getSegments(),
                message.getCost(),
                message.getRequestedBy(),
                message.getApprovedBy(),
                message.getCreatedAt(),
                message.getSentAt(),
                message.getDeliveredAt(),
                message.getError()
        );
    }

    private SmsTemplateDto toDto(SmsTemplate template) {
        return new SmsTemplateDto(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getBodyEn(),
                template.getBodyAm(),
                template.getCategory().name(),
                template.isActive()
        );
    }

    private SmsCategory parseCategory(String raw) {
        if (raw == null || raw.isBlank()) return SmsCategory.ALERT;
        try {
            return SmsCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown SMS category: " + raw);
        }
    }

    private int segments(String body) {
        return Math.max(1, (int) Math.ceil(body.length() / 160.0));
    }

    private String normalizePhone(String phone) {
        if (phone == null) return null;
        return phone.replaceAll("[\\s\\-()]", "").trim();
    }

    private String mask(String accountNo) {
        if (accountNo == null || accountNo.length() <= 4) return accountNo;
        return "****" + accountNo.substring(accountNo.length() - 4);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
