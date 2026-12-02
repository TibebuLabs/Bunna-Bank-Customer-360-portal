package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AccountStatus;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Permission;
import et.bunnabank.customer360.domain.UnlockRequest;
import et.bunnabank.customer360.domain.UnlockRequestType;
import et.bunnabank.customer360.domain.UnlockStatus;
import et.bunnabank.customer360.dto.CreateUnlockRequest;
import et.bunnabank.customer360.dto.OtpResponse;
import et.bunnabank.customer360.dto.UnlockListResponse;
import et.bunnabank.customer360.dto.UnlockRequestDto;
import et.bunnabank.customer360.dto.UnlockStatsDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.UnlockRequestRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UnlockService {

    private static final Set<UnlockStatus> OPEN_STATUSES = Set.of(
            UnlockStatus.PENDING_VERIFICATION,
            UnlockStatus.PENDING_APPROVAL,
            UnlockStatus.APPROVED
    );

    private final UnlockRequestRepository requestRepository;
    private final AccountRepository accountRepository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final boolean demoEnabled;
    private final SecureRandom random = new SecureRandom();

    public UnlockService(
            UnlockRequestRepository requestRepository,
            AccountRepository accountRepository,
            AppUserRepository userRepository,
            AccessService accessService,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            @Value("${app.demo.enabled:false}") boolean demoEnabled
    ) {
        this.requestRepository = requestRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.demoEnabled = demoEnabled;
    }

    @Transactional
    public OtpResponse create(String username, CreateUnlockRequest request) {
        AppUser user = requireUser(username);
        Account account = accountRepository.findByAccountNo(request.accountNo().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        accessService.assertCanAccess(user, account);

        if (requestRepository.existsByAccountNoAndStatusIn(account.getAccountNo(), OPEN_STATUSES)) {
            throw new ApiException(HttpStatus.CONFLICT, "There is already an open request for this account");
        }

        UnlockRequest entity = new UnlockRequest();
        entity.setAccountNo(account.getAccountNo());
        entity.setCustomerName(account.getCustomer().getFullName());
        entity.setRequestType(parseType(request.requestType()));
        entity.setReason(request.reason().trim());
        entity.setRequestedBy(username);
        entity.setStatus(UnlockStatus.PENDING_VERIFICATION);

        String otp = String.format("%06d", random.nextInt(1_000_000));
        entity.setOtpHash(passwordEncoder.encode(otp));
        entity.setOtpExpiresAt(LocalDateTime.now().plusMinutes(10));
        entity.setReferenceCode("UNL-" + String.format("%06d", random.nextInt(1_000_000)));
        requestRepository.save(entity);

        auditService.log(username, "UNLOCK_REQUEST", "UnlockRequest",
                String.valueOf(entity.getId()), "Requested " + entity.getRequestType() + " for " + account.getAccountNo());

        return new OtpResponse(
                "Verification code generated. Confirm it to send the request to a supervisor.",
                entity.getId(),
                entity.getReferenceCode(),
                entity.getOtpExpiresAt(),
                demoEnabled ? otp : null
        );
    }

    @Transactional
    public UnlockRequestDto verifyOtp(String username, Long id, String code) {
        UnlockRequest entity = requireRequest(id);
        if (entity.getStatus() != UnlockStatus.PENDING_VERIFICATION) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This request is not awaiting verification");
        }
        if (entity.getOtpExpiresAt() != null && entity.getOtpExpiresAt().isBefore(LocalDateTime.now())) {
            entity.setStatus(UnlockStatus.EXPIRED);
            requestRepository.save(entity);
            throw new ApiException(HttpStatus.BAD_REQUEST, "The verification code has expired. Start a new request.");
        }
        if (entity.getOtpAttempts() >= 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Too many incorrect attempts. Start a new request.");
        }
        if (code == null || entity.getOtpHash() == null || !passwordEncoder.matches(code.trim(), entity.getOtpHash())) {
            entity.setOtpAttempts(entity.getOtpAttempts() + 1);
            requestRepository.save(entity);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Incorrect verification code");
        }

        entity.setStatus(UnlockStatus.PENDING_APPROVAL);
        entity.setVerifiedBy(username);
        entity.setOtpHash(null);
        entity.setOtpExpiresAt(null);
        requestRepository.save(entity);
        auditService.log(username, "UNLOCK_VERIFY", "UnlockRequest", String.valueOf(id), "Verification code confirmed");
        return toDto(entity);
    }

    @Transactional
    public UnlockRequestDto approve(String username, Long id, String note) {
        UnlockRequest entity = requireRequest(id);
        if (entity.getStatus() != UnlockStatus.PENDING_APPROVAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only requests awaiting approval can be approved");
        }

        entity.setStatus(UnlockStatus.COMPLETED);
        entity.setApprovedBy(username);
        entity.setDecisionNote(trimToNull(note));
        entity.setCompletedAt(LocalDateTime.now());
        requestRepository.save(entity);

        if (entity.getRequestType() == UnlockRequestType.UNLOCK) {
            accountRepository.findByAccountNo(entity.getAccountNo()).ifPresent(account -> {
                if (account.getAccountStatus() != AccountStatus.ACTIVE) {
                    account.setAccountStatus(AccountStatus.ACTIVE);
                    accountRepository.save(account);
                }
            });
        }

        auditService.log(username, "UNLOCK_APPROVE", "UnlockRequest", String.valueOf(id), "Approved " + entity.getAccountNo());
        return toDto(entity);
    }

    @Transactional
    public UnlockRequestDto reject(String username, Long id, String note) {
        UnlockRequest entity = requireRequest(id);
        if (entity.getStatus() != UnlockStatus.PENDING_APPROVAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only requests awaiting approval can be rejected");
        }
        entity.setStatus(UnlockStatus.REJECTED);
        entity.setApprovedBy(username);
        entity.setDecisionNote(trimToNull(note));
        entity.setCompletedAt(LocalDateTime.now());
        requestRepository.save(entity);
        auditService.log(username, "UNLOCK_REJECT", "UnlockRequest", String.valueOf(id), "Rejected " + entity.getAccountNo());
        return toDto(entity);
    }

    @Transactional(readOnly = true)
    public UnlockListResponse list(String username, String status) {
        AppUser user = requireUser(username);
        boolean canSeeAll = user.getRole().getPermissions().contains(Permission.UNLOCK_APPROVE);

        List<UnlockRequest> entities;
        if (status != null && !status.isBlank()) {
            UnlockStatus parsed = parseStatus(status);
            if (canSeeAll) {
                entities = requestRepository.findByStatusOrderByCreatedAtAsc(parsed);
            } else {
                entities = requestRepository.findByRequestedByOrderByCreatedAtDesc(username)
                        .stream().filter(r -> r.getStatus() == parsed).toList();
            }
        } else if (canSeeAll) {
            entities = requestRepository.findAllByOrderByCreatedAtDesc();
        } else {
            entities = requestRepository.findByRequestedByOrderByCreatedAtDesc(username);
        }

        List<UnlockRequestDto> dtos = entities.stream().map(this::toDto).toList();
        return new UnlockListResponse(dtos, dtos.size());
    }

    @Transactional(readOnly = true)
    public UnlockStatsDto stats() {
        long pending = requestRepository.countByStatus(UnlockStatus.PENDING_VERIFICATION)
                + requestRepository.countByStatus(UnlockStatus.PENDING_APPROVAL);
        long completed = requestRepository.countByStatus(UnlockStatus.COMPLETED);
        long rejected = requestRepository.countByStatus(UnlockStatus.REJECTED);
        return new UnlockStatsDto(pending, completed, rejected, requestRepository.count());
    }

    private UnlockRequest requireRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Unlock request not found"));
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private UnlockRequestType parseType(String raw) {
        if (raw == null || raw.isBlank()) return UnlockRequestType.UNLOCK;
        try {
            return UnlockRequestType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown request type: " + raw);
        }
    }

    private UnlockStatus parseStatus(String raw) {
        try {
            return UnlockStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown status: " + raw);
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UnlockRequestDto toDto(UnlockRequest entity) {
        return new UnlockRequestDto(
                entity.getId(),
                entity.getCustomerName(),
                entity.getAccountNo(),
                entity.getRequestType().name(),
                entity.getReason(),
                entity.getStatus().name(),
                entity.getRequestedBy(),
                entity.getVerifiedBy(),
                entity.getApprovedBy(),
                entity.getDecisionNote(),
                entity.getReferenceCode(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getCompletedAt()
        );
    }
}
