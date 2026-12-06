package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.AlertRecord;
import et.bunnabank.customer360.domain.AlertRule;
import et.bunnabank.customer360.domain.AlertSeverity;
import et.bunnabank.customer360.domain.AlertStatus;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.domain.ChannelEvent;
import et.bunnabank.customer360.domain.ChannelEventStatus;
import et.bunnabank.customer360.domain.ChannelEventType;
import et.bunnabank.customer360.domain.ChannelType;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.SmsCategory;
import et.bunnabank.customer360.domain.SmsPriority;
import et.bunnabank.customer360.dto.AlertRecordDto;
import et.bunnabank.customer360.dto.AlertRuleDto;
import et.bunnabank.customer360.dto.AlertRuleRequest;
import et.bunnabank.customer360.dto.AlertStatsDto;
import et.bunnabank.customer360.dto.ChannelEventDto;
import et.bunnabank.customer360.dto.ChannelIngestRequest;
import et.bunnabank.customer360.dto.ChannelIngestResponse;
import et.bunnabank.customer360.dto.SmsMessageDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.AlertRecordRepository;
import et.bunnabank.customer360.repository.AlertRuleRepository;
import et.bunnabank.customer360.repository.ChannelEventRepository;
import et.bunnabank.customer360.repository.CustomerRepository;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ChannelAlertService {

    private static final DateTimeFormatter REF_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[a-zA-Z0-9_]+}");

    private final ChannelEventRepository eventRepository;
    private final AlertRuleRepository ruleRepository;
    private final AlertRecordRepository alertRepository;
    private final AccountRepository accountRepository;
    private final AppUserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AccessService accessService;
    private final SmsService smsService;
    private final AuditService auditService;

    private final String webhookToken;
    private final String operationsPhone;

    public ChannelAlertService(
            ChannelEventRepository eventRepository,
            AlertRuleRepository ruleRepository,
            AlertRecordRepository alertRepository,
            AccountRepository accountRepository,
            AppUserRepository userRepository,
            CustomerRepository customerRepository,
            SmsService smsService,
            AuditService auditService,
            AccessService accessService,
            @Value("${app.alerts.webhook-token}") String webhookToken,
            @Value("${app.alerts.operations-phone:0911000001}") String operationsPhone
    ) {
        this.eventRepository = eventRepository;
        this.ruleRepository = ruleRepository;
        this.alertRepository = alertRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.smsService = smsService;
        this.auditService = auditService;
        this.accessService = accessService;
        this.webhookToken = webhookToken;
        this.operationsPhone = operationsPhone;
    }

    // ------------------------------------------------------------------
    // Ingestion pipeline
    // ------------------------------------------------------------------

    @Transactional
    public ChannelIngestResponse ingestWebhook(String token, ChannelIngestRequest request) {
        if (token == null || !token.equals(webhookToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid channel webhook token");
        }
        return ingest(request, "channel-gateway");
    }

    @Transactional
    public ChannelIngestResponse ingest(ChannelIngestRequest request, String actor) {
        ChannelType channel = parseChannel(request.channel());
        ChannelEventType eventType = parseEventType(request.eventType());

        String dedupe = buildDedupe(request, channel, eventType);
        Optional<ChannelEvent> previous = eventRepository.findByDedupeKey(dedupe);
        if (previous.isPresent()) {
            assertIngestScope(actor, previous.get().getBranchCode());
            return duplicateResponse(previous.get(), "Duplicate event ignored");
        }

        String eventRef = trimToNull(request.eventRef());
        if (eventRef == null) {
            eventRef = "EVT-" + REF_TIME.format(LocalDateTime.now()) + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        }
        Optional<ChannelEvent> sameRef = eventRepository.findByEventRef(eventRef);
        if (sameRef.isPresent()) {
            assertIngestScope(actor, sameRef.get().getBranchCode());
            return duplicateResponse(sameRef.get(), "Event reference already processed");
        }

        Account account = resolveAccount(request);
        Customer customer = resolveCustomer(request, account);
        String accountNo = firstNonBlank(request.accountNo(), account != null ? account.getAccountNo() : null);
        String customerNo = firstNonBlank(request.customerNo(), customer != null ? customer.getCustomerNo() : null);
        String customerName = customer != null ? customer.getFullName() : null;
        String phone = firstNonBlank(request.phone(), customer != null ? customer.getPhoneNo() : null);
        String customerBranch = customer != null ? uniqueCustomerBranch(customer) : null;
        if (account == null && customer != null && request.branchCode() != null
                && !customer.getAccounts().isEmpty()
                && customer.getAccounts().stream().noneMatch(a -> request.branchCode().equals(a.getBranchCode()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "The customer does not belong to the requested branch");
        }
        String branchCode = account != null
                ? account.getBranchCode()
                : firstNonBlank(customerBranch, request.branchCode());
        assertIngestScope(actor, branchCode);
        BigDecimal amount = request.amount();
        String currency = firstNonBlank(request.currency(), "ETB");
        String errorCode = trimToNull(request.errorCode());
        String errorMessage = truncate(trimToNull(request.errorMessage()), 500);
        LocalDateTime occurredAt = request.occurredAt() != null ? request.occurredAt() : LocalDateTime.now();
        AlertSeverity derived = deriveSeverity(channel, eventType, amount, errorCode);

        ChannelEvent event = new ChannelEvent();
        event.setEventRef(eventRef);
        event.setChannel(channel);
        event.setEventType(eventType);
        event.setStatus(ChannelEventStatus.RECEIVED);
        event.setSeverity(derived);
        event.setAccountNo(accountNo);
        event.setCustomerNo(customerNo);
        event.setCustomerName(customerName);
        event.setPhone(phone);
        event.setBranchCode(branchCode);
        event.setAmount(amount);
        event.setCurrency(currency);
        event.setTxnRef(trimToNull(request.txnRef()));
        event.setErrorCode(errorCode);
        event.setErrorMessage(errorMessage);
        event.setSource(truncate(firstNonBlank(request.source(), channel.name() + "_GATEWAY"), 60));
        event.setPayload(truncate(request.payload(), 10000));
        event.setDedupeKey(dedupe);
        event.setOccurredAt(occurredAt);
        event.setReceivedAt(LocalDateTime.now());
        eventRepository.save(event);

        AlertRule rule = matchRule(channel, eventType, amount, errorCode);
        if (rule == null) {
            event.setStatus(ChannelEventStatus.IGNORED);
            event.setProcessedAt(LocalDateTime.now());
            eventRepository.save(event);
            return new ChannelIngestResponse(eventRef, event.getStatus().name(), null, derived.name(),
                    null, false, false, "No active alert rule matched this event");
        }

        if (rule.getCooldownMinutes() > 0 && accountNo != null) {
            Optional<AlertRecord> recent = alertRepository
                    .findTopByAccountNoAndRuleCodeAndEventTypeAndCreatedAtAfterOrderByCreatedAtDesc(
                            accountNo, rule.getCode(), eventType,
                            LocalDateTime.now().minusMinutes(rule.getCooldownMinutes()));
            if (recent.isPresent()) {
                event.setStatus(ChannelEventStatus.DUPLICATE);
                event.setSeverity(recent.get().getSeverity());
                event.setAlertReference(recent.get().getReference());
                event.setProcessedAt(LocalDateTime.now());
                eventRepository.save(event);
                return duplicateResponse(event, "Suppressed by alert cooldown");
            }
        }

        AlertSeverity severity = rule.getSeverity().max(derived);
        AlertRecord alert = new AlertRecord();
        alert.setReference("ALR-" + REF_TIME.format(LocalDateTime.now()) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        alert.setEventRef(eventRef);
        alert.setRuleCode(rule.getCode());
        alert.setChannel(channel);
        alert.setEventType(eventType);
        alert.setSeverity(severity);
        alert.setStatus(AlertStatus.OPEN);
        alert.setAccountNo(accountNo);
        alert.setCustomerNo(customerNo);
        alert.setCustomerName(customerName);
        alert.setPhone(phone);
        alert.setBranchCode(branchCode);
        alert.setAmount(amount);
        alert.setCurrency(currency);
        alert.setErrorCode(errorCode);
        alert.setErrorMessage(errorMessage);
        alert.setSummary(buildSummary(channel, eventType, customerName, accountNo, amount, currency, errorCode));
        alertRepository.save(alert);

        event.setAlertReference(alert.getReference());
        event.setSeverity(severity);
        event.setStatus(ChannelEventStatus.MATCHED);

        boolean customerRequested = request.notifyCustomer() == null || request.notifyCustomer();
        boolean operationsRequested = request.notifyOperations() == null || request.notifyOperations();
        int notifications = notify(alert, rule, customerRequested, operationsRequested, actor);
        event.setStatus(notifications > 0 ? ChannelEventStatus.NOTIFIED : ChannelEventStatus.MATCHED);
        event.setProcessedAt(LocalDateTime.now());
        alertRepository.save(alert);
        eventRepository.save(event);

        auditService.log(actor, "CHANNEL_EVENT_INGEST", "ChannelEvent", eventRef,
                channel + "/" + eventType + " -> " + alert.getReference() + " (" + severity + ")", branchCode);
        auditService.log(actor, "ALERT_CREATED", "AlertRecord", alert.getReference(),
                alert.getSummary(), branchCode);

        return new ChannelIngestResponse(eventRef, event.getStatus().name(), alert.getReference(),
                severity.name(), rule.getCode(), alert.isCustomerNotified(), alert.isOperationsNotified(),
                notifications > 0 ? "Alert created and notifications dispatched" : "Alert created without notifications");
    }

    /**
     * Re-sends the customer and/or operations notification for an alert.
     * Returns the number of SMS actually dispatched.
     */
    @Transactional
    public AlertRecordDto resendNotification(Long id, boolean customer, boolean operations, String actor) {
        AlertRecord alert = findAlertForUser(id, actor);
        AlertRule rule = ruleFor(alert);
        int sent = notify(alert, rule, customer, operations, actor);
        alertRepository.save(alert);
        auditService.log(actor, "ALERT_NOTIFY", "AlertRecord", alert.getReference(),
                "Manual resend, dispatched=" + sent);
        return toDto(alert);
    }

    // ------------------------------------------------------------------
    // Alert lifecycle
    // ------------------------------------------------------------------

    @Transactional
    public AlertRecordDto acknowledge(Long id, String note, String actor) {
        AlertRecord alert = findAlertForUser(id, actor);
        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resolved alerts cannot be acknowledged");
        }
        alert.setStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedBy(actor);
        alert.setAcknowledgedAt(LocalDateTime.now());
        if (note != null && !note.isBlank()) alert.setResolutionNote(note.trim());
        alertRepository.save(alert);
        auditService.log(actor, "ALERT_ACKNOWLEDGE", "AlertRecord", alert.getReference(), note);
        return toDto(alert);
    }

    @Transactional
    public AlertRecordDto escalate(Long id, String note, String actor) {
        AlertRecord alert = findAlertForUser(id, actor);
        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resolved alerts cannot be escalated");
        }
        alert.setStatus(AlertStatus.ESCALATED);
        if (note != null && !note.isBlank()) alert.setResolutionNote(note.trim());
        alertRepository.save(alert);
        AlertRule rule = ruleFor(alert);
        notify(alert, rule, false, true, actor);
        alertRepository.save(alert);
        auditService.log(actor, "ALERT_ESCALATE", "AlertRecord", alert.getReference(), note);
        return toDto(alert);
    }

    @Transactional
    public AlertRecordDto resolve(Long id, String note, String actor) {
        AlertRecord alert = findAlertForUser(id, actor);
        alert.setStatus(AlertStatus.RESOLVED);
        alert.setResolvedBy(actor);
        alert.setResolvedAt(LocalDateTime.now());
        alert.setResolutionNote(note == null ? null : note.trim());
        alertRepository.save(alert);
        auditService.log(actor, "ALERT_RESOLVE", "AlertRecord", alert.getReference(), note);
        return toDto(alert);
    }

    // ------------------------------------------------------------------
    // Queries / stats
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AlertRecordDto> alerts(String status, String severity, String channel, String eventType,
                                       String q, LocalDateTime from, LocalDateTime to, int limit, String username) {
        String branchCode = branchScope(username);
        Specification<AlertRecord> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (branchCode != null) predicates.add(cb.equal(root.get("branchCode"), branchCode));
            if (hasText(status)) predicates.add(cb.equal(root.get("status"), parseAlertStatus(status)));
            if (hasText(severity)) predicates.add(cb.equal(root.get("severity"), parseSeverity(severity)));
            if (hasText(channel)) predicates.add(cb.equal(root.get("channel"), parseChannel(channel)));
            if (hasText(eventType)) predicates.add(cb.equal(root.get("eventType"), parseEventType(eventType)));
            if (hasText(q)) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("reference")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("customerName"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("accountNo"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("phone"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("errorCode"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("summary"), "")), like)
                ));
            }
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int size = limit <= 0 ? 100 : Math.min(limit, 500);
        return alertRepository.findAll(spec, PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ChannelEventDto> events(String channel, String eventType, String status, String q,
                                        LocalDateTime from, LocalDateTime to, int limit, String username) {
        String branchCode = branchScope(username);
        Specification<ChannelEvent> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (branchCode != null) predicates.add(cb.equal(root.get("branchCode"), branchCode));
            if (hasText(channel)) predicates.add(cb.equal(root.get("channel"), parseChannel(channel)));
            if (hasText(eventType)) predicates.add(cb.equal(root.get("eventType"), parseEventType(eventType)));
            if (hasText(status)) predicates.add(cb.equal(root.get("status"), parseEventStatus(status)));
            if (hasText(q)) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("eventRef")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("customerName"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("accountNo"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("errorCode"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("txnRef"), "")), like)
                ));
            }
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int size = limit <= 0 ? 100 : Math.min(limit, 500);
        return eventRepository.findAll(spec, PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "occurredAt")))
                .getContent().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AlertRecordDto alert(Long id, String username) {
        return toDto(findAlertForUser(id, username));
    }

    @Transactional(readOnly = true)
    public AlertStatsDto stats(String username) {
        String branchCode = branchScope(username);
        Specification<AlertRecord> scope = (root, query, cb) -> branchCode == null
                ? cb.conjunction()
                : cb.equal(root.get("branchCode"), branchCode);
        List<AlertRecord> all = alertRepository.findAll(scope);
        Map<String, Long> byChannel = new TreeMap<>();
        Map<String, Long> bySeverity = new TreeMap<>();
        Map<String, Long> byEventType = new TreeMap<>();
        Map<String, Long> errorCounts = new TreeMap<>();
        LocalDate today = LocalDate.now();
        long todayCount = 0;
        long customerNotified = 0;
        long operationsNotified = 0;

        for (AlertRecord alert : all) {
            byChannel.merge(alert.getChannel().name(), 1L, Long::sum);
            bySeverity.merge(alert.getSeverity().name(), 1L, Long::sum);
            byEventType.merge(alert.getEventType().name(), 1L, Long::sum);
            if (alert.getErrorCode() != null) errorCounts.merge(alert.getErrorCode(), 1L, Long::sum);
            if (alert.getCreatedAt() != null && alert.getCreatedAt().toLocalDate().equals(today)) todayCount++;
            if (alert.isCustomerNotified()) customerNotified++;
            if (alert.isOperationsNotified()) operationsNotified++;
        }

        Map<String, Long> topErrors = new LinkedHashMap<>();
        errorCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> topErrors.put(entry.getKey(), entry.getValue()));

        long total = all.size();
        long notified = all.stream().filter(a -> a.isCustomerNotified() || a.isOperationsNotified()).count();
        return new AlertStatsDto(
                total,
                countStatus(all, AlertStatus.OPEN),
                countStatus(all, AlertStatus.ACKNOWLEDGED),
                countStatus(all, AlertStatus.ESCALATED),
                countStatus(all, AlertStatus.RESOLVED),
                todayCount,
                countSeverity(all, AlertSeverity.CRITICAL),
                countSeverity(all, AlertSeverity.HIGH),
                customerNotified,
                operationsNotified,
                percentage(notified, total),
                byChannel,
                bySeverity,
                byEventType,
                topErrors,
                alertRepository.findAll(scope, PageRequest.of(0, 10,
                                Sort.by(Sort.Direction.DESC, "createdAt")))
                        .getContent().stream().map(this::toDto).toList()
        );
    }

    // ------------------------------------------------------------------
    // Rules
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AlertRuleDto> rules() {
        return ruleRepository.findAllByOrderByPriorityAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public AlertRuleDto createRule(AlertRuleRequest request, String actor) {
        requireBankWide(actor);
        if (request.code() == null || request.code().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rule code is required");
        }
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (ruleRepository.findByCode(code).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "A rule with this code already exists");
        }
        AlertRule rule = new AlertRule();
        rule.setCode(code);
        applyRule(rule, request, true);
        ruleRepository.save(rule);
        auditService.log(actor, "ALERT_RULE_CREATE", "AlertRule", String.valueOf(rule.getId()), rule.getCode());
        return toDto(rule);
    }

    @Transactional
    public AlertRuleDto updateRule(Long id, AlertRuleRequest request, String actor) {
        requireBankWide(actor);
        AlertRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alert rule not found"));
        applyRule(rule, request, false);
        ruleRepository.save(rule);
        auditService.log(actor, "ALERT_RULE_UPDATE", "AlertRule", String.valueOf(id), rule.getCode());
        return toDto(rule);
    }

    @Transactional
    public AlertRuleDto toggleRule(Long id, boolean active, String actor) {
        requireBankWide(actor);
        AlertRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alert rule not found"));
        rule.setActive(active);
        ruleRepository.save(rule);
        auditService.log(actor, active ? "ALERT_RULE_ENABLE" : "ALERT_RULE_DISABLE",
                "AlertRule", String.valueOf(id), rule.getCode());
        return toDto(rule);
    }

    private void applyRule(AlertRule rule, AlertRuleRequest request, boolean creating) {
        if (creating) {
            if (request.name() == null || request.name().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Rule name is required");
            }
            rule.setName(request.name().trim());
        } else if (request.name() != null && !request.name().isBlank()) {
            rule.setName(request.name().trim());
        }
        rule.setChannel(hasText(request.channel()) && !"ANY".equalsIgnoreCase(request.channel())
                ? parseChannel(request.channel()) : null);
        rule.setEventType(hasText(request.eventType()) && !"ANY".equalsIgnoreCase(request.eventType())
                ? parseEventType(request.eventType()) : null);
        rule.setMinAmount(request.minAmount());
        rule.setMaxAmount(request.maxAmount());
        rule.setErrorCodePattern(trimToNull(request.errorCodePattern()));
        rule.setSeverity(hasText(request.severity()) ? parseSeverity(request.severity()) : AlertSeverity.MEDIUM);
        rule.setNotifyCustomer(request.notifyCustomer() == null || request.notifyCustomer());
        rule.setNotifyOperations(request.notifyOperations() == null || request.notifyOperations());
        rule.setOperationsPhone(trimToNull(request.operationsPhone()));
        rule.setCustomerTemplateCode(trimToNull(request.customerTemplateCode()));
        rule.setOperationsTemplateCode(trimToNull(request.operationsTemplateCode()));
        rule.setPriority(request.priority() == null ? 100 : request.priority());
        rule.setCooldownMinutes(request.cooldownMinutes() == null ? 15 : Math.max(0, request.cooldownMinutes()));
        rule.setActive(request.active() == null || request.active());
        rule.setDescription(trimToNull(request.description()));
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    private int notify(AlertRecord alert, AlertRule rule, boolean customer, boolean operations, String actor) {
        int sent = 0;
        Map<String, String> variables = variables(alert);
        SmsPriority priority = smsPriority(alert.getSeverity());

        if (customer && rule.isNotifyCustomer() && hasText(alert.getPhone())) {
            String customerTemplate = firstNonBlank(rule.getCustomerTemplateCode(), "TXN_FAILED_CUSTOMER");
            SmsMessageDto sms = smsService.sendSystem(customerTemplate, customerFallback(alert),
                    alert.getPhone(), variables, SmsCategory.TRANSACTION, "AlertRecord", alert.getReference(),
                    alert.getBranchCode(), actor, priority, true);
            if (sms != null) {
                alert.setCustomerSmsId(sms.id());
                alert.setCustomerNotified(true);
                sent++;
            }
        }

        if (operations && rule.isNotifyOperations()) {
            String phone = firstNonBlank(rule.getOperationsPhone(), operationsPhone);
            String operationsTemplate = firstNonBlank(rule.getOperationsTemplateCode(), "TXN_FAILED_OPS");
            SmsMessageDto sms = smsService.sendSystem(operationsTemplate, operationsFallback(alert), phone,
                    variables, SmsCategory.ALERT, "AlertRecord", alert.getReference(),
                    alert.getBranchCode(), actor, priority, false);
            if (sms != null) {
                alert.setOperationsSmsId(sms.id());
                alert.setOperationsNotified(true);
                sent++;
            }
        }
        return sent;
    }

    private AlertRule matchRule(ChannelType channel, ChannelEventType eventType, BigDecimal amount, String errorCode) {
        for (AlertRule rule : ruleRepository.findByActiveTrueOrderByPriorityAsc()) {
            if (rule.getChannel() != null && rule.getChannel() != channel) continue;
            if (rule.getEventType() != null && rule.getEventType() != eventType) continue;
            if (rule.getMinAmount() != null && (amount == null || amount.compareTo(rule.getMinAmount()) < 0)) continue;
            if (rule.getMaxAmount() != null && (amount == null || amount.compareTo(rule.getMaxAmount()) > 0)) continue;
            if (hasText(rule.getErrorCodePattern())) {
                if (errorCode == null) continue;
                try {
                    if (!Pattern.compile(rule.getErrorCodePattern(), Pattern.CASE_INSENSITIVE)
                            .matcher(errorCode).find()) continue;
                } catch (Exception ex) {
                    continue;
                }
            }
            return rule;
        }
        return fallbackRule();
    }

    private AlertRule fallbackRule() {
        AlertRule rule = new AlertRule();
        rule.setCode("DEFAULT_FALLBACK");
        rule.setName("Default channel failure handling");
        rule.setSeverity(AlertSeverity.MEDIUM);
        rule.setNotifyCustomer(true);
        rule.setNotifyOperations(true);
        rule.setPriority(9999);
        rule.setCooldownMinutes(5);
        rule.setActive(true);
        rule.setCustomerTemplateCode("TXN_FAILED_CUSTOMER");
        rule.setOperationsTemplateCode("TXN_FAILED_OPS");
        rule.setDescription("Fallback rule used when no configured rule matches");
        return rule;
    }

    private AlertRule ruleFor(AlertRecord alert) {
        if (alert.getRuleCode() == null) return fallbackRule();
        return ruleRepository.findByCode(alert.getRuleCode()).orElseGet(this::fallbackRule);
    }

    private AlertSeverity deriveSeverity(ChannelType channel, ChannelEventType type, BigDecimal amount, String errorCode) {
        AlertSeverity severity = switch (type) {
            case FRAUD_SUSPECTED -> AlertSeverity.CRITICAL;
            case SYSTEM_ERROR, PROVIDER_ERROR, NETWORK_ERROR -> AlertSeverity.HIGH;
            case TXN_TIMEOUT, AUTH_FAILURE, LIMIT_EXCEEDED, INSUFFICIENT_FUNDS -> AlertSeverity.MEDIUM;
            default -> AlertSeverity.LOW;
        };
        if (errorCode != null) {
            String code = errorCode.toUpperCase(Locale.ROOT);
            if (code.contains("FRAUD")) severity = AlertSeverity.CRITICAL;
            else if (code.contains("TIMEOUT") || code.contains("UNAVAILABLE") || code.contains("DOWN")) {
                severity = severity.max(AlertSeverity.HIGH);
            }
        }
        if (amount != null) {
            if (amount.compareTo(new BigDecimal("100000")) >= 0) severity = severity.max(AlertSeverity.CRITICAL);
            else if (amount.compareTo(new BigDecimal("25000")) >= 0) severity = severity.max(AlertSeverity.HIGH);
            else if (amount.compareTo(new BigDecimal("5000")) >= 0) severity = severity.max(AlertSeverity.MEDIUM);
        }
        if (channel == ChannelType.SWIFT || channel == ChannelType.API) {
            severity = severity.max(AlertSeverity.HIGH);
        }
        return severity;
    }

    private Account resolveAccount(ChannelIngestRequest request) {
        if (hasText(request.accountNo())) {
            Optional<Account> account = accountRepository.findByAccountNo(request.accountNo().trim());
            if (account.isPresent()) return account.get();
        }
        return null;
    }

    private Customer resolveCustomer(ChannelIngestRequest request, Account account) {
        if (account != null) return account.getCustomer();
        if (hasText(request.customerNo())) {
            Optional<Customer> customer = customerRepository.findByCustomerNo(request.customerNo().trim());
            if (customer.isPresent()) return customer.get();
        }
        if (hasText(request.phone())) {
            Optional<Customer> customer = customerRepository.findByPhoneNo(request.phone().trim());
            if (customer.isPresent()) return customer.get();
        }
        return null;
    }

    private String buildDedupe(ChannelIngestRequest request, ChannelType channel, ChannelEventType eventType) {
        String explicit = trimToNull(request.dedupeKey());
        if (explicit != null) return truncate(explicit, 160);
        if (hasText(request.txnRef())) return truncate(channel + "|" + eventType + "|TXN|" + request.txnRef(), 160);
        if (hasText(request.eventRef())) return truncate(channel + "|" + eventType + "|EVT|" + request.eventRef(), 160);
        String account = firstNonBlank(request.accountNo(), request.customerNo(), request.phone(), "UNKNOWN");
        LocalDateTime at = request.occurredAt() != null ? request.occurredAt().withNano(0) : LocalDateTime.now().withNano(0);
        return truncate(channel + "|" + eventType + "|" + account + "|" + firstNonBlank(request.errorCode(), "NA")
                + "|" + at, 160);
    }

    private ChannelIngestResponse duplicateResponse(ChannelEvent event, String message) {
        return new ChannelIngestResponse(event.getEventRef(), event.getStatus().name(),
                event.getAlertReference(), event.getSeverity().name(), null,
                false, false, message);
    }

    private AlertRecord findAlert(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alert not found"));
    }

    private AlertRecord findAlertForUser(Long id, String username) {
        AlertRecord alert = findAlert(id);
        AppUser user = requireUser(username);
        accessService.assertCanAccessBranch(user, alert.getBranchCode(), "This alert belongs to another branch");
        return alert;
    }

    private String branchScope(String username) {
        return accessService.scopeBranch(requireUser(username));
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private void requireBankWide(String username) {
        Role role = requireUser(username).getRole();
        if (role != Role.SUPER_ADMIN && role != Role.IT_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only Super Admin or IT Admin can manage bank-wide alert rules");
        }
    }

    private void assertIngestScope(String actor, String branchCode) {
        userRepository.findByUsername(actor).ifPresent(user -> {
            if (!accessService.canAccessBranch(user, branchCode)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "The event belongs to another branch");
            }
        });
    }

    private String uniqueCustomerBranch(Customer customer) {
        List<String> branches = customer.getAccounts().stream()
                .map(Account::getBranchCode)
                .filter(code -> code != null && !code.isBlank())
                .distinct()
                .toList();
        return branches.size() == 1 ? branches.get(0) : null;
    }

    private long countStatus(List<AlertRecord> alerts, AlertStatus status) {
        return alerts.stream().filter(a -> a.getStatus() == status).count();
    }

    private long countSeverity(List<AlertRecord> alerts, AlertSeverity severity) {
        return alerts.stream().filter(a -> a.getSeverity() == severity).count();
    }

    private double percentage(long numerator, long denominator) {
        if (denominator <= 0) return 0;
        return BigDecimal.valueOf(numerator * 100.0 / denominator)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private Map<String, String> variables(AlertRecord alert) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("name", firstNonBlank(alert.getCustomerName(), "Customer"));
        vars.put("customer", firstNonBlank(alert.getCustomerName(), "Customer"));
        vars.put("account", mask(alert.getAccountNo()));
        vars.put("amount", formatAmount(alert.getAmount()));
        vars.put("currency", firstNonBlank(alert.getCurrency(), "ETB"));
        vars.put("channel", alert.getChannel().name());
        vars.put("event", alert.getEventType().name().replace('_', ' '));
        vars.put("errorCode", firstNonBlank(alert.getErrorCode(), "N/A"));
        vars.put("error", firstNonBlank(alert.getErrorMessage(), alert.getEventType().name()));
        vars.put("reference", alert.getReference());
        vars.put("severity", alert.getSeverity().name());
        vars.put("branch", firstNonBlank(alert.getBranchCode(), "N/A"));
        vars.put("phone", firstNonBlank(alert.getPhone(), "N/A"));
        LocalDateTime created = alert.getCreatedAt() != null ? alert.getCreatedAt() : LocalDateTime.now();
        vars.put("date", created.toLocalDate().toString());
        vars.put("time", created.toLocalTime().withNano(0).toString());
        return vars;
    }

    private String customerFallback(AlertRecord alert) {
        return "Bunna Bank: {event} on {channel} for account {account} could not be completed. "
                + "Amount ETB {amount}. Reference {reference}. " + firstNonBlank(alert.getErrorMessage(), "")
                + " Call 8390 if you need help.";
    }

    private String operationsFallback(AlertRecord alert) {
        return "Bunna Bank ALERT {severity}: {event} on {channel}. Customer {name}, account {account}, "
                + "ETB {amount}. Error {errorCode}. Reference {reference}. Branch {branch}.";
    }

    private String buildSummary(ChannelType channel, ChannelEventType eventType, String customerName,
                                String accountNo, BigDecimal amount, String currency, String errorCode) {
        StringBuilder summary = new StringBuilder();
        summary.append(channel).append(' ').append(eventType.name().replace('_', ' '));
        if (customerName != null) summary.append(" for ").append(customerName);
        if (accountNo != null) summary.append(" (").append(mask(accountNo)).append(')');
        if (amount != null) summary.append(" amount ").append(currency).append(' ').append(formatAmount(amount));
        if (errorCode != null) summary.append(" error ").append(errorCode);
        return truncate(summary.toString(), 700);
    }

    private SmsPriority smsPriority(AlertSeverity severity) {
        return switch (severity) {
            case CRITICAL -> SmsPriority.CRITICAL;
            case HIGH -> SmsPriority.HIGH;
            case MEDIUM -> SmsPriority.NORMAL;
            default -> SmsPriority.LOW;
        };
    }

    private AlertRecordDto toDto(AlertRecord alert) {
        return new AlertRecordDto(
                alert.getId(), alert.getReference(), alert.getEventRef(), alert.getRuleCode(),
                alert.getChannel().name(), alert.getEventType().name(), alert.getSeverity().name(),
                alert.getStatus().name(), alert.getAccountNo(), alert.getCustomerNo(), alert.getCustomerName(),
                alert.getPhone(), alert.getBranchCode(), alert.getAmount(), alert.getCurrency(),
                alert.getErrorCode(), alert.getErrorMessage(), alert.getSummary(),
                alert.isCustomerNotified(), alert.isOperationsNotified(),
                alert.getCustomerSmsId(), alert.getOperationsSmsId(),
                alert.getAcknowledgedBy(), alert.getAcknowledgedAt(),
                alert.getResolvedBy(), alert.getResolvedAt(), alert.getResolutionNote(),
                alert.getCreatedAt(), alert.getUpdatedAt()
        );
    }

    private ChannelEventDto toDto(ChannelEvent event) {
        return new ChannelEventDto(
                event.getId(), event.getEventRef(), event.getChannel().name(), event.getEventType().name(),
                event.getStatus().name(), event.getSeverity().name(), event.getAccountNo(), event.getCustomerNo(),
                event.getCustomerName(), event.getPhone(), event.getBranchCode(), event.getAmount(),
                event.getCurrency(), event.getTxnRef(), event.getErrorCode(), event.getErrorMessage(),
                event.getSource(), event.getAlertReference(), event.getOccurredAt(), event.getReceivedAt(),
                event.getProcessedAt()
        );
    }

    private AlertRuleDto toDto(AlertRule rule) {
        return new AlertRuleDto(
                rule.getId(), rule.getCode(), rule.getName(),
                rule.getChannel() != null ? rule.getChannel().name() : null,
                rule.getEventType() != null ? rule.getEventType().name() : null,
                rule.getMinAmount(), rule.getMaxAmount(), rule.getErrorCodePattern(),
                rule.getSeverity().name(), rule.isNotifyCustomer(), rule.isNotifyOperations(),
                rule.getOperationsPhone(), rule.getCustomerTemplateCode(), rule.getOperationsTemplateCode(),
                rule.getPriority(), rule.getCooldownMinutes(), rule.isActive(), rule.getDescription(),
                rule.getUpdatedAt()
        );
    }

    private ChannelType parseChannel(String raw) {
        try {
            return ChannelType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown channel: " + raw);
        }
    }

    private ChannelEventType parseEventType(String raw) {
        try {
            return ChannelEventType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown channel event type: " + raw);
        }
    }

    private ChannelEventStatus parseEventStatus(String raw) {
        try {
            return ChannelEventStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown channel event status: " + raw);
        }
    }

    private AlertSeverity parseSeverity(String raw) {
        try {
            return AlertSeverity.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown alert severity: " + raw);
        }
    }

    private AlertStatus parseAlertStatus(String raw) {
        try {
            return AlertStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown alert status: " + raw);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String mask(String accountNo) {
        if (accountNo == null || accountNo.length() <= 4) return firstNonBlank(accountNo, "N/A");
        return "****" + accountNo.substring(accountNo.length() - 4);
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format(Locale.US, "%,.2f", amount);
    }
}
