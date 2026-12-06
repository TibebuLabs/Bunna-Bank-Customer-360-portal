package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.SmsCategory;
import et.bunnabank.customer360.domain.SmsEvent;
import et.bunnabank.customer360.domain.SmsEventType;
import et.bunnabank.customer360.domain.SmsMessage;
import et.bunnabank.customer360.domain.SmsOptOut;
import et.bunnabank.customer360.domain.SmsPriority;
import et.bunnabank.customer360.domain.SmsStatus;
import et.bunnabank.customer360.domain.SmsTemplate;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.BulkSmsRequest;
import et.bunnabank.customer360.dto.BulkSmsResponse;
import et.bunnabank.customer360.dto.CreateSmsTemplateRequest;
import et.bunnabank.customer360.dto.InboundSmsRequest;
import et.bunnabank.customer360.dto.InboundSmsResponse;
import et.bunnabank.customer360.dto.SendSmsRequest;
import et.bunnabank.customer360.dto.SmsAnalyticsDto;
import et.bunnabank.customer360.dto.SmsDailyVolumeDto;
import et.bunnabank.customer360.dto.SmsDeliveryCallbackRequest;
import et.bunnabank.customer360.dto.SmsDetailDto;
import et.bunnabank.customer360.dto.SmsEventDto;
import et.bunnabank.customer360.dto.SmsMessageDto;
import et.bunnabank.customer360.dto.SmsOptOutDto;
import et.bunnabank.customer360.dto.SmsProviderStatDto;
import et.bunnabank.customer360.dto.SmsStatsDto;
import et.bunnabank.customer360.dto.SmsTemplateDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.CustomerRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.SmsEventRepository;
import et.bunnabank.customer360.repository.SmsMessageRepository;
import et.bunnabank.customer360.repository.SmsOptOutRepository;
import et.bunnabank.customer360.repository.SmsTemplateRepository;
import et.bunnabank.customer360.security.AccessService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

@Service
public class SmsService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{7,15}$");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[a-zA-Z0-9_]+}");

    private final SmsMessageRepository messageRepository;
    private final SmsTemplateRepository templateRepository;
    private final SmsEventRepository eventRepository;
    private final SmsOptOutRepository optOutRepository;
    private final CustomerRepository customerRepository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;
    private final AuditService auditService;

    private final BigDecimal costPerSegment;
    private final String inboundToken;
    private final String callbackToken;
    private final String providerName;
    private final int maxAttempts;
    private final int retryDelayMinutes;
    private final boolean autoDeliver;

    public SmsService(
            SmsMessageRepository messageRepository,
            SmsTemplateRepository templateRepository,
            SmsEventRepository eventRepository,
            SmsOptOutRepository optOutRepository,
            CustomerRepository customerRepository,
            AppUserRepository userRepository,
            AccessService accessService,
            AuditService auditService,
            @Value("${app.sms.default-cost-per-segment:0.35}") BigDecimal costPerSegment,
            @Value("${app.sms.inbound-token}") String inboundToken,
            @Value("${app.sms.callback-token}") String callbackToken,
            @Value("${app.sms.provider:DEMO}") String providerName,
            @Value("${app.sms.max-attempts:3}") int maxAttempts,
            @Value("${app.sms.retry-delay-minutes:2}") int retryDelayMinutes,
            @Value("${app.sms.auto-deliver:true}") boolean autoDeliver
    ) {
        this.messageRepository = messageRepository;
        this.templateRepository = templateRepository;
        this.eventRepository = eventRepository;
        this.optOutRepository = optOutRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.auditService = auditService;
        this.costPerSegment = costPerSegment;
        this.inboundToken = inboundToken;
        this.callbackToken = callbackToken;
        this.providerName = providerName;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.retryDelayMinutes = Math.max(1, retryDelayMinutes);
        this.autoDeliver = autoDeliver;
    }

    // ------------------------------------------------------------------
    // Templates
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<SmsTemplateDto> templates() {
        return templateRepository.findByActiveTrueOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public SmsTemplateDto createTemplate(CreateSmsTemplateRequest request, String actor) {
        requireBankWide(actor);
        if (templateRepository.findByCode(request.code().trim().toUpperCase(Locale.ROOT)).isPresent()) {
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

    // ------------------------------------------------------------------
    // Sending
    // ------------------------------------------------------------------

    @Transactional
    public SmsMessageDto send(String username, SendSmsRequest request) {
        String phone = normalizePhone(request.toPhone());
        if (!isValidPhone(phone)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Recipient phone number is invalid");
        }
        String branchCode = branchScope(username);
        assertRecipientInScope(phone, branchCode);
        SmsMessage message = createMessage(username, phone, request.templateCode(), request.message(),
                request.category(), request.priority(), request.scheduledAt(), request.language(),
                request.relatedType(), request.relatedId(), null, true, branchCode, false);
        auditService.log(username, message.getStatus() == SmsStatus.SCHEDULED ? "SMS_SCHEDULE" : "SMS_SEND",
                "SmsMessage", String.valueOf(message.getId()), message.getToPhone());
        return toDto(message);
    }

    /**
     * Used by the alert engine. Returns the created message so the alert can
     * store the exact SMS id for later tracing. Returns null when there is no
     * usable recipient phone.
     */
    @Transactional
    public SmsMessageDto sendSystem(String templateCode, String fallbackBody, String phone,
                                    Map<String, String> variables, SmsCategory category,
                                    String relatedType, String relatedId, String branchCode, String actor,
                                    SmsPriority priority, boolean respectOptOut) {
        String normalized = normalizePhone(phone);
        if (!isValidPhone(normalized)) return null;

        String body = fallbackBody;
        String code = trimToNull(templateCode);
        if (code != null) {
            Optional<SmsTemplate> template = templateRepository.findByCode(code.toUpperCase(Locale.ROOT));
            if (template.isPresent() && template.get().getBodyEn() != null) {
                body = template.get().getBodyEn();
            }
        }
        body = render(body, variables);
        if (body == null || body.isBlank()) return null;

        SmsMessage message = createMessage(actor, normalized, code, body, category.name(), priority.name(),
                null, "EN", relatedType, relatedId, null, respectOptOut, branchCode, true);
        return toDto(message);
    }

    @Transactional
    public BulkSmsResponse sendBulk(String username, BulkSmsRequest request) {
        String branchCode = branchScope(username);
        String batchId = "BULK-" + System.currentTimeMillis();
        Set<String> uniquePhones = new LinkedHashSet<>();
        int invalid = 0;
        for (String raw : request.toPhones()) {
            String phone = normalizePhone(raw);
            if (!isValidPhone(phone)) {
                invalid++;
            } else {
                uniquePhones.add(phone);
            }
        }

        // Validate the message once before creating any row.
        String probeTemplate = trimToNull(request.templateCode());
        boolean hasTemplate = probeTemplate != null
                && templateRepository.findByCode(probeTemplate.toUpperCase(Locale.ROOT)).isPresent();
        if (!hasTemplate && (request.message() == null || request.message().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message body or a template is required");
        }

        for (String phone : uniquePhones) {
            assertRecipientInScope(phone, branchCode);
        }

        int queued = 0;
        int scheduled = 0;
        int skipped = 0;
        List<String> skippedPhones = new ArrayList<>();

        for (String phone : uniquePhones) {
            if (isOptedOut(phone)) {
                skipped++;
                skippedPhones.add(phone);
                continue;
            }
            SmsMessage message = createMessage(username, phone, request.templateCode(), request.message(),
                    request.category(), request.priority(), request.scheduledAt(), request.language(),
                    request.relatedType(), request.relatedId(), batchId, false, branchCode, false);
            if (message.getStatus() == SmsStatus.SCHEDULED) {
                scheduled++;
            } else {
                queued++;
            }
        }

        auditService.log(username, "SMS_BULK_SEND", "SmsBatch", batchId,
                "requested=" + request.toPhones().size() + " queued=" + queued
                        + " scheduled=" + scheduled + " skipped=" + skipped + " invalid=" + invalid);

        return new BulkSmsResponse(batchId, request.toPhones().size(), queued, skipped, invalid, scheduled, skippedPhones);
    }

    private SmsMessage createMessage(String actor, String phone, String templateCode, String message,
                                     String category, String priority, LocalDateTime scheduledAt,
                                     String language, String relatedType, String relatedId,
                                     String batchId, boolean respectOptOut, String branchCode, boolean allowOtp) {
        String code = trimToNull(templateCode);
        String body = message;
        SmsCategory resolvedCategory = parseCategory(category);
        String lang = normalizeLanguage(language);

        if (code != null) {
            String lookupCode = code;
            SmsTemplate template = templateRepository.findByCode(lookupCode.toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SMS template not found: " + lookupCode));
            code = template.getCode();
            if (body == null || body.isBlank()) {
                body = "AM".equals(lang) && template.getBodyAm() != null ? template.getBodyAm() : template.getBodyEn();
            }
            if (category == null || category.isBlank()) resolvedCategory = template.getCategory();
        }

        if (!allowOtp && resolvedCategory == SmsCategory.OTP) {
            throw new ApiException(HttpStatus.FORBIDDEN, "OTP messages can only be sent by an authentication workflow");
        }

        if (body == null || body.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message body or a template is required");
        }

        SmsMessage entity = new SmsMessage();
        entity.setTemplateCode(code);
        entity.setToPhone(phone);
        entity.setBody(body.trim());
        entity.setCategory(resolvedCategory);
        entity.setProvider(providerName);
        entity.setSegments(segments(body));
        entity.setCost(costPerSegment.multiply(BigDecimal.valueOf(segments(body))));
        entity.setRelatedType(trimToNull(relatedType));
        entity.setRelatedId(trimToNull(relatedId));
        entity.setRequestedBy(actor);
        entity.setPriority(parsePriority(priority));
        entity.setLanguage(lang);
        entity.setMaxAttempts(maxAttempts);
        entity.setBatchId(trimToNull(batchId));
        Optional<Customer> recipient = customerRepository.findByPhoneNo(phone);
        entity.setCustomerNo(recipient.map(Customer::getCustomerNo).orElse(null));
        entity.setBranchCode(branchCode != null ? branchCode : recipient.map(this::uniqueCustomerBranch).orElse(null));

        boolean blocked = respectOptOut && isOptedOut(phone)
                && resolvedCategory != SmsCategory.OTP && resolvedCategory != SmsCategory.SERVICE;
        if (blocked) {
            entity.setStatus(SmsStatus.BLOCKED);
            entity.setFailureCode("OPTED_OUT");
            entity.setError("Recipient has opted out of alert SMS");
            entity.setCost(BigDecimal.ZERO);
            messageRepository.save(entity);
            event(entity, SmsEventType.CREATED, "Message created for " + phone, actor);
            event(entity, SmsEventType.BLOCKED, "Blocked because the recipient replied STOP", actor);
            return entity;
        }

        boolean future = scheduledAt != null && scheduledAt.isAfter(LocalDateTime.now());
        if (future) {
            entity.setStatus(SmsStatus.SCHEDULED);
            entity.setScheduledAt(scheduledAt);
            entity.setNextAttemptAt(scheduledAt);
        } else {
            entity.setStatus(SmsStatus.QUEUED);
        }

        messageRepository.save(entity);
        event(entity, SmsEventType.CREATED,
                "Message created with " + entity.getSegments() + " segment(s) and priority " + entity.getPriority(), actor);
        event(entity, future ? SmsEventType.SCHEDULED : SmsEventType.QUEUED,
                future ? "Scheduled for " + scheduledAt : "Queued for immediate dispatch", actor);

        if (!future) {
            dispatch(entity, actor);
        }
        return entity;
    }

    private void dispatch(SmsMessage message, String actor) {
        if (message.getStatus() == SmsStatus.CANCELLED || message.getStatus() == SmsStatus.DELIVERED) return;

        message.setAttempts(message.getAttempts() + 1);
        message.setLastAttemptAt(LocalDateTime.now());
        message.setProvider(providerName);
        message.setProviderMessageId(providerName + "-" + message.getId() + "-" + message.getAttempts()
                + "-" + Long.toHexString(System.nanoTime()));
        message.setProviderStatus("ACCEPTED");
        message.setSentAt(LocalDateTime.now());
        message.setNextAttemptAt(null);
        message.setError(null);
        message.setFailureCode(null);
        message.setStatus(SmsStatus.SENT);
        messageRepository.save(message);
        event(message, SmsEventType.DISPATCHED,
                "Handed to " + providerName + " as " + message.getProviderMessageId(), actor);
        event(message, SmsEventType.SENT, "Provider accepted the message", actor);

        if (autoDeliver) {
            message.setStatus(SmsStatus.DELIVERED);
            message.setDeliveredAt(LocalDateTime.now());
            message.setProviderStatus("DELIVERED");
            messageRepository.save(message);
            event(message, SmsEventType.DELIVERED, "Demo provider delivery receipt received", providerName);
        }
    }

    // ------------------------------------------------------------------
    // Operations: retry / cancel / callback / scheduler
    // ------------------------------------------------------------------

    @Transactional
    public SmsMessageDto retry(Long id, String actor) {
        SmsMessage message = findMessage(id, branchScope(actor));
        if (message.getStatus() == SmsStatus.DELIVERED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Delivered messages cannot be retried");
        }
        if (message.getStatus() == SmsStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cancelled messages cannot be retried");
        }
        message.setStatus(SmsStatus.QUEUED);
        message.setNextAttemptAt(LocalDateTime.now());
        message.setError(null);
        message.setFailureCode(null);
        message.setMaxAttempts(Math.max(message.getMaxAttempts(), message.getAttempts() + 1));
        messageRepository.save(message);
        event(message, SmsEventType.NOTE, "Manual retry requested by " + actor, actor);
        dispatch(message, actor);
        auditService.log(actor, "SMS_RETRY", "SmsMessage", String.valueOf(id), message.getToPhone());
        return toDto(message);
    }

    @Transactional
    public SmsMessageDto cancel(Long id, String actor) {
        SmsMessage message = findMessage(id, branchScope(actor));
        if (message.getStatus() == SmsStatus.DELIVERED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Delivered messages cannot be cancelled");
        }
        if (message.getStatus() == SmsStatus.CANCELLED) {
            return toDto(message);
        }
        message.setStatus(SmsStatus.CANCELLED);
        message.setCancelledAt(LocalDateTime.now());
        message.setNextAttemptAt(null);
        messageRepository.save(message);
        event(message, SmsEventType.CANCELLED, "Cancelled by " + actor, actor);
        auditService.log(actor, "SMS_CANCEL", "SmsMessage", String.valueOf(id), message.getToPhone());
        return toDto(message);
    }

    @Transactional
    public SmsMessageDto callback(String token, SmsDeliveryCallbackRequest request) {
        if (token == null || !token.equals(callbackToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid SMS callback token");
        }
        SmsMessage message = messageRepository.findFirstByProviderMessageIdOrderByIdDesc(request.providerMessageId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Unknown provider message id"));
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        event(message, SmsEventType.CALLBACK_RECEIVED,
                "Gateway callback status=" + status + (request.error() != null ? " error=" + request.error() : ""),
                providerName);

        if ("DELIVERED".equals(status)) {
            message.setStatus(SmsStatus.DELIVERED);
            message.setDeliveredAt(request.occurredAt() != null ? request.occurredAt() : LocalDateTime.now());
            message.setProviderStatus("DELIVERED");
            message.setError(null);
            message.setFailureCode(null);
            event(message, SmsEventType.DELIVERED, "Delivery receipt confirmed", providerName);
        } else if ("FAILED".equals(status) || "REJECTED".equals(status) || "UNDELIVERED".equals(status)) {
            message.setProviderStatus(status);
            message.setFailureCode(trimToNull(request.failureCode()) != null ? request.failureCode() : "PROVIDER_FAILURE");
            message.setError(trimToNull(request.error()) != null ? request.error() : "Provider reported failure");
            if (message.getAttempts() < message.getMaxAttempts()) {
                message.setStatus(SmsStatus.RETRYING);
                message.setNextAttemptAt(LocalDateTime.now().plusMinutes(retryDelayMinutes));
                event(message, SmsEventType.RETRY_SCHEDULED,
                        "Retry " + (message.getAttempts() + 1) + " of " + message.getMaxAttempts()
                                + " in " + retryDelayMinutes + " minute(s)", providerName);
            } else {
                message.setStatus(SmsStatus.FAILED);
                event(message, SmsEventType.FAILED, "Provider failed after " + message.getAttempts() + " attempt(s)", providerName);
                event(message, SmsEventType.RETRY_EXHAUSTED, "Automatic retry limit reached", providerName);
            }
        } else {
            message.setStatus(SmsStatus.SENT);
            message.setProviderStatus(status);
        }
        messageRepository.save(message);
        auditService.log("sms-gateway", "SMS_CALLBACK", "SmsMessage", String.valueOf(message.getId()), status,
                message.getBranchCode());
        return toDto(message);
    }

    @Transactional
    public int processDueMessages() {
        List<SmsMessage> due = messageRepository.findTop100ByStatusInAndNextAttemptAtBeforeOrderByNextAttemptAtAsc(
                List.of(SmsStatus.SCHEDULED, SmsStatus.RETRYING, SmsStatus.QUEUED), LocalDateTime.now());
        for (SmsMessage message : due) {
            event(message, SmsEventType.NOTE, "Scheduler picked the message for dispatch", "scheduler");
            dispatch(message, "scheduler");
        }
        return due.size();
    }

    // ------------------------------------------------------------------
    // Query / analytics
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<SmsMessageDto> messages(String status, String category, String q,
                                        LocalDateTime from, LocalDateTime to, int limit, String username) {
        Specification<SmsMessage> spec = specification(status, category, q, from, to, branchScope(username));
        int size = limit <= 0 ? 100 : Math.min(limit, 500);
        return messageRepository.findAll(spec, PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SmsMessageDto> messagesForPhone(String phone, String username) {
        String branchCode = branchScope(username);
        List<SmsMessage> messages = branchCode == null
                ? messageRepository.findTop50ByToPhoneOrderByCreatedAtDesc(normalizePhone(phone))
                : messageRepository.findTop50ByToPhoneAndBranchCodeOrderByCreatedAtDesc(
                        normalizePhone(phone), branchCode);
        return messages
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SmsDetailDto messageDetail(Long id, String username) {
        SmsMessage message = findMessage(id, branchScope(username));
        List<SmsEventDto> events = eventRepository.findByMessageIdOrderByOccurredAtAscIdAsc(id)
                .stream().map(this::toDto).toList();
        return new SmsDetailDto(toDto(message), events);
    }

    @Transactional(readOnly = true)
    public SmsStatsDto stats(String username) {
        String branchCode = branchScope(username);
        long total = branchCode == null ? messageRepository.count() : messageRepository.countByBranchCode(branchCode);
        long delivered = countStatus(branchCode, SmsStatus.DELIVERED);
        return new SmsStatsDto(
                total,
                countStatus(branchCode, SmsStatus.QUEUED),
                countStatus(branchCode, SmsStatus.SCHEDULED),
                countStatus(branchCode, SmsStatus.SENT),
                delivered,
                countStatus(branchCode, SmsStatus.FAILED),
                countStatus(branchCode, SmsStatus.RETRYING),
                countStatus(branchCode, SmsStatus.CANCELLED),
                countStatus(branchCode, SmsStatus.BLOCKED),
                percentage(delivered, total),
                branchCode == null ? messageRepository.totalCost() : messageRepository.totalCostByBranchCode(branchCode)
        );
    }

    @Transactional(readOnly = true)
    public SmsAnalyticsDto analytics(String username) {
        String branchCode = branchScope(username);
        List<SmsMessage> all = messageRepository.findAll(
                specification(null, null, null, null, null, branchCode));
        Map<String, Long> byStatus = new TreeMap<>();
        Map<String, Long> byCategory = new TreeMap<>();
        Map<String, Long> failureReasons = new TreeMap<>();
        Map<String, long[]> providerCounters = new TreeMap<>();

        for (SmsMessage message : all) {
            byStatus.merge(message.getStatus().name(), 1L, Long::sum);
            byCategory.merge(message.getCategory().name(), 1L, Long::sum);
            if (message.getStatus() == SmsStatus.FAILED || message.getStatus() == SmsStatus.BLOCKED
                    || message.getStatus() == SmsStatus.RETRYING) {
                String reason = message.getFailureCode() != null ? message.getFailureCode() : "UNKNOWN";
                failureReasons.merge(reason, 1L, Long::sum);
            }
            String provider = message.getProvider() != null ? message.getProvider() : "UNKNOWN";
            long[] counters = providerCounters.computeIfAbsent(provider, key -> new long[3]);
            counters[0]++;
            if (message.getStatus() == SmsStatus.DELIVERED) counters[1]++;
            if (message.getStatus() == SmsStatus.FAILED) counters[2]++;
        }

        List<SmsDailyVolumeDto> daily = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            long total = 0;
            long delivered = 0;
            long failed = 0;
            for (SmsMessage message : all) {
                LocalDate created = message.getCreatedAt() != null ? message.getCreatedAt().toLocalDate() : null;
                if (date.equals(created)) {
                    total++;
                    if (message.getStatus() == SmsStatus.DELIVERED) delivered++;
                    if (message.getStatus() == SmsStatus.FAILED) failed++;
                }
            }
            daily.add(new SmsDailyVolumeDto(date, total, delivered, failed));
        }

        List<SmsProviderStatDto> providers = new ArrayList<>();
        providerCounters.forEach((provider, counters) -> providers.add(new SmsProviderStatDto(
                provider, counters[0], counters[1], counters[2], percentage(counters[1], counters[0]))));

        long total = all.size();
        long delivered = countStatus(all, SmsStatus.DELIVERED);
        return new SmsAnalyticsDto(
                total,
                countStatus(all, SmsStatus.QUEUED),
                countStatus(all, SmsStatus.SCHEDULED),
                countStatus(all, SmsStatus.SENT),
                delivered,
                countStatus(all, SmsStatus.FAILED),
                countStatus(all, SmsStatus.RETRYING),
                countStatus(all, SmsStatus.CANCELLED),
                countStatus(all, SmsStatus.BLOCKED),
                percentage(delivered, total),
                branchCode == null ? messageRepository.totalCost() : messageRepository.totalCostByBranchCode(branchCode),
                byStatus,
                byCategory,
                failureReasons,
                daily,
                providers
        );
    }

    // ------------------------------------------------------------------
    // Inbound + opt-out
    // ------------------------------------------------------------------

    @Transactional
    public InboundSmsResponse inbound(String token, InboundSmsRequest request) {
        if (token == null || !token.equals(inboundToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid inbound SMS token");
        }

        String from = normalizePhone(request.from());
        if (!isValidPhone(from)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid sender phone number");
        }
        String text = request.text().trim();
        String command = text.toUpperCase(Locale.ROOT);
        String reply;
        SmsEventType lifecycleEvent = SmsEventType.INBOUND_REPLY;

        Optional<Customer> customer = customerRepository.findByPhoneNo(from);
        if (command.startsWith("STOP")) {
            SmsOptOut optOut = optOutRepository.findByPhone(from).orElseGet(() -> {
                SmsOptOut created = new SmsOptOut();
                created.setPhone(from);
                return created;
            });
            optOut.setActive(true);
            optOut.setReason("Customer replied STOP to " + from);
            optOut.setSource("INBOUND_SMS");
            optOutRepository.save(optOut);
            reply = "Bunna Bank: you have been unsubscribed from SMS alerts. Reply START to opt back in.";
            lifecycleEvent = SmsEventType.OPT_OUT;
            auditService.log("sms-gateway", "SMS_OPT_OUT", "SmsOptOut", String.valueOf(optOut.getId()), from,
                    customer.map(this::uniqueCustomerBranch).orElse(null));
        } else if (command.startsWith("START") || command.startsWith("UNSTOP")) {
            Optional<SmsOptOut> optOut = optOutRepository.findByPhone(from);
            optOut.ifPresent(existing -> {
                existing.setActive(false);
                existing.setReason("Customer opted back in");
                optOutRepository.save(existing);
            });
            reply = "Bunna Bank: you are subscribed to SMS alerts again.";
            lifecycleEvent = SmsEventType.OPT_IN;
            auditService.log("sms-gateway", "SMS_OPT_IN", "SmsOptOut", from, "Customer opted back in",
                    customer.map(this::uniqueCustomerBranch).orElse(null));
        } else if (command.startsWith("BAL")) {
            reply = customer.map(this::balanceReply)
                    .orElse("Bunna Bank: no account is linked to this phone number.");
        } else if (command.startsWith("HELP")) {
            reply = "Bunna Bank SMS: reply BAL for your balance, STOP to opt out, START to opt in, HELP for this menu.";
        } else {
            reply = "Bunna Bank: thank you for your message. Reply BAL for balance or HELP for help.";
        }

        SmsMessage message = new SmsMessage();
        message.setToPhone(from);
        message.setBody(reply);
        message.setCategory(SmsCategory.SERVICE);
        message.setStatus(SmsStatus.DELIVERED);
        message.setProvider("INBOUND");
        message.setProviderStatus("DELIVERED");
        message.setRequestedBy("sms-gateway");
        customer.ifPresent(value -> {
            message.setCustomerNo(value.getCustomerNo());
            message.setBranchCode(uniqueCustomerBranch(value));
        });
        message.setPriority(SmsPriority.NORMAL);
        message.setSegments(segments(reply));
        message.setCost(BigDecimal.ZERO);
        message.setSentAt(LocalDateTime.now());
        message.setDeliveredAt(LocalDateTime.now());
        messageRepository.save(message);

        event(message, SmsEventType.INBOUND_RECEIVED, "From " + from + ": " + truncate(text, 300), "sms-gateway");
        event(message, lifecycleEvent, "Automatic reply generated: " + command.split("\\s+")[0], "sms-gateway");

        return new InboundSmsResponse(reply);
    }

    @Transactional(readOnly = true)
    public List<SmsOptOutDto> optOuts(String username) {
        String branchCode = branchScope(username);
        Set<String> branchPhones = branchCode == null
                ? Set.of()
                : customerRepository.findPhoneNumbersByAccountBranchCode(branchCode);
        return optOutRepository.findAllByOrderByUpdatedAtDesc().stream()
                .filter(optOut -> branchCode == null || branchPhones.contains(normalizePhone(optOut.getPhone())))
                .map(this::toDto).toList();
    }

    @Transactional
    public SmsOptOutDto restoreOptOut(String phone, String actor) {
        String normalized = normalizePhone(phone);
        assertRecipientInScope(normalized, branchScope(actor));
        SmsOptOut optOut = optOutRepository.findByPhone(normalized)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No opt-out found for this phone"));
        optOut.setActive(false);
        optOut.setReason("Re-enabled by " + actor);
        optOutRepository.save(optOut);
        auditService.log(actor, "SMS_OPT_IN", "SmsOptOut", String.valueOf(optOut.getId()), normalized);
        return toDto(optOut);
    }

    public boolean isOptedOut(String phone) {
        String normalized = normalizePhone(phone);
        return normalized != null && optOutRepository.existsByPhoneAndActiveTrue(normalized);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public static String render(String template, Map<String, String> variables) {
        if (template == null) return null;
        String result = template;
        if (variables != null) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                result = result.replace("{" + entry.getKey() + "}",
                        entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return PLACEHOLDER.matcher(result).replaceAll("").trim();
    }

    private Specification<SmsMessage> specification(String status, String category, String q,
                                                    LocalDateTime from, LocalDateTime to, String branchCode) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (branchCode != null) predicates.add(cb.equal(root.get("branchCode"), branchCode));
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseStatus(status)));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(root.get("category"), parseCategory(category)));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("toPhone")), like),
                        cb.like(cb.lower(root.get("body")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("requestedBy"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("templateCode"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("batchId"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("customerNo"), "")), like)
                ));
            }
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private SmsMessage findMessage(Long id, String branchCode) {
        SmsMessage message = messageRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SMS message not found"));
        if (branchCode != null && !branchCode.equals(message.getBranchCode())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SMS message not found");
        }
        return message;
    }

    private long countStatus(String branchCode, SmsStatus status) {
        return branchCode == null
                ? messageRepository.countByStatus(status)
                : messageRepository.countByBranchCodeAndStatus(branchCode, status);
    }

    private String branchScope(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        return accessService.scopeBranch(user);
    }

    private void requireBankWide(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (user.getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only Super Admin can manage bank-wide SMS templates");
        }
    }

    private void assertRecipientInScope(String phone, String branchCode) {
        if (branchCode == null) return;
        Customer customer = customerRepository.findByPhoneNo(phone)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,
                        "Branch staff can only message customers assigned to their branch"));
        boolean assigned = customer.getAccounts().stream()
                .anyMatch(account -> branchCode.equals(account.getBranchCode()));
        if (!assigned) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Branch staff can only message customers assigned to their branch");
        }
    }

    private String uniqueCustomerBranch(Customer customer) {
        Set<String> branches = customer.getAccounts().stream()
                .map(Account::getBranchCode)
                .filter(branch -> branch != null && !branch.isBlank())
                .collect(java.util.stream.Collectors.toSet());
        return branches.size() == 1 ? branches.iterator().next() : null;
    }

    private void event(SmsMessage message, SmsEventType type, String detail, String actor) {
        SmsEvent event = new SmsEvent();
        event.setMessageId(message.getId());
        event.setEventType(type);
        event.setDetail(truncate(detail, 1000));
        event.setActor(actor);
        event.setProviderMessageId(message.getProviderMessageId());
        event.setOccurredAt(LocalDateTime.now());
        eventRepository.save(event);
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
                message.getProviderMessageId(),
                message.getSegments(),
                message.getCost(),
                message.getRequestedBy(),
                message.getApprovedBy(),
                message.getCreatedAt(),
                message.getSentAt(),
                message.getDeliveredAt(),
                message.getError(),
                message.getFailureCode(),
                message.getAttempts(),
                message.getMaxAttempts(),
                message.getLastAttemptAt(),
                message.getScheduledAt(),
                message.getNextAttemptAt(),
                message.getPriority().name(),
                message.getBatchId(),
                message.getCustomerNo(),
                message.getLanguage(),
                message.getProviderStatus(),
                message.getRelatedType(),
                message.getRelatedId()
        );
    }

    private SmsEventDto toDto(SmsEvent event) {
        return new SmsEventDto(
                event.getId(),
                event.getMessageId(),
                event.getEventType().name(),
                event.getDetail(),
                event.getActor(),
                event.getProviderMessageId(),
                event.getOccurredAt()
        );
    }

    private SmsOptOutDto toDto(SmsOptOut optOut) {
        return new SmsOptOutDto(
                optOut.getId(),
                optOut.getPhone(),
                optOut.isActive(),
                optOut.getReason(),
                optOut.getSource(),
                optOut.getCreatedAt(),
                optOut.getUpdatedAt()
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

    public SmsStatus parseStatus(String raw) {
        try {
            return SmsStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown SMS status: " + raw);
        }
    }

    private SmsPriority parsePriority(String raw) {
        if (raw == null || raw.isBlank()) return SmsPriority.NORMAL;
        try {
            return SmsPriority.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown SMS priority: " + raw);
        }
    }

    private String normalizeLanguage(String raw) {
        if (raw == null || raw.isBlank()) return "EN";
        String value = raw.trim().toUpperCase(Locale.ROOT);
        return "AM".equals(value) ? "AM" : "EN";
    }

    private int segments(String body) {
        return Math.max(1, (int) Math.ceil(body.length() / 160.0));
    }

    private String normalizePhone(String phone) {
        if (phone == null) return null;
        return phone.replaceAll("[\\s\\-()]", "").trim();
    }

    private boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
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

    private String mask(String accountNo) {
        if (accountNo == null || accountNo.length() <= 4) return accountNo;
        return "****" + accountNo.substring(accountNo.length() - 4);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }

    private long countStatus(List<SmsMessage> messages, SmsStatus status) {
        return messages.stream().filter(message -> message.getStatus() == status).count();
    }

    private double percentage(long numerator, long denominator) {
        if (denominator <= 0) return 0;
        return BigDecimal.valueOf(numerator * 100.0 / denominator)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
