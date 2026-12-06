package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.CbsResetPasswordResponse;
import et.bunnabank.customer360.dto.CbsUserDto;
import et.bunnabank.customer360.dto.CbsUserListResponse;
import et.bunnabank.customer360.dto.CbsUserStatsDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Branch-scoped administration of CBS / ERP staff logins.
 *
 * <p>A branch manager sees and unlocks only staff attached to their own branch.
 * IT administrators and super administrators operate bank-wide.</p>
 */
@Service
public class CbsUserService {

    private static final Set<Role> HEAD_OFFICE_ROLES = Set.of(
            Role.SUPER_ADMIN, Role.COMPLIANCE, Role.IT_ADMIN
    );
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";

    private final AppUserRepository userRepository;
    private final AccessService accessService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    public CbsUserService(
            AppUserRepository userRepository,
            AccessService accessService,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public CbsUserListResponse list(String actor, String status, String query) {
        AppUser actingUser = requireUser(actor);
        String branchCode = accessService.scopeBranch(actingUser);
        List<AppUser> users = branchCode == null
                ? userRepository.findAllByOrderByFullNameAsc()
                : userRepository.findByBranchCodeOrderByFullNameAsc(branchCode);

        String normalizedStatus = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        List<CbsUserDto> filtered = users.stream()
                .filter(user -> switch (normalizedStatus) {
                    case "LOCKED", "INACTIVE", "DISABLED" -> !user.isActive();
                    case "ACTIVE", "ENABLED" -> user.isActive();
                    default -> true;
                })
                .filter(user -> q.isEmpty() || matches(user, q))
                .map(this::toDto)
                .toList();

        return new CbsUserListResponse(filtered, filtered.size());
    }

    @Transactional(readOnly = true)
    public CbsUserStatsDto stats(String actor) {
        CbsUserListResponse response = list(actor, "ALL", null);
        long active = response.users().stream().filter(CbsUserDto::active).count();
        long locked = response.total() - active;
        return new CbsUserStatsDto(response.total(), active, locked);
    }

    @Transactional
    public CbsUserDto unlock(String actor, String userId, String remarks) {
        AppUser actingUser = requireUser(actor);
        AppUser target = userRepository.findByUsername(userId.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No CBS user found with User ID " + userId.trim()));
        return unlockTarget(actor, actingUser, target, remarks);
    }

    @Transactional
    public CbsUserDto unlockById(String actor, Long id, String remarks) {
        AppUser actingUser = requireUser(actor);
        AppUser target = requireUserById(id);
        return unlockTarget(actor, actingUser, target, remarks);
    }

    private CbsUserDto unlockTarget(String actor, AppUser actingUser, AppUser target, String remarks) {
        assertCanManage(actingUser, target);

        target.setActive(true);
        userRepository.save(target);

        auditService.log(actor, "CBS_USER_UNLOCK", "User", String.valueOf(target.getId()),
                "Unlocked @" + target.getUsername() + remarksSuffix(remarks));
        return toDto(target);
    }

    @Transactional
    public CbsUserDto lock(String actor, Long id, String remarks) {
        AppUser actingUser = requireUser(actor);
        AppUser target = requireUserById(id);
        assertCanManage(actingUser, target);
        if (target.getUsername().equals(actor)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot lock your own account");
        }

        target.setActive(false);
        userRepository.save(target);
        auditService.log(actor, "CBS_USER_LOCK", "User", String.valueOf(target.getId()),
                "Locked @" + target.getUsername() + remarksSuffix(remarks));
        return toDto(target);
    }

    @Transactional
    public CbsResetPasswordResponse resetErpPassword(String actor, Long id) {
        AppUser actingUser = requireUser(actor);
        AppUser target = requireUserById(id);
        assertCanManage(actingUser, target);

        String temporaryPassword = generateTemporaryPassword();
        target.setPassword(passwordEncoder.encode(temporaryPassword));
        userRepository.save(target);
        auditService.log(actor, "ERP_PASSWORD_RESET", "User", String.valueOf(target.getId()),
                "Temporary ERP password issued for @" + target.getUsername());

        return new CbsResetPasswordResponse(
                target.getId(),
                target.getUsername(),
                target.getFullName(),
                temporaryPassword,
                "Temporary password generated. Share it once; the user must change it after signing in."
        );
    }

    private void assertCanManage(AppUser actingUser, AppUser target) {
        accessService.assertCanManageUser(actingUser, target);
        if (!accessService.isBankWide(actingUser) && HEAD_OFFICE_ROLES.contains(target.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Head-office accounts can only be managed by a super administrator or IT administrator");
        }
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private AppUser requireUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private boolean matches(AppUser user, String query) {
        return contains(user.getUsername(), query)
                || contains(user.getFullName(), query)
                || contains(user.getEmail(), query)
                || contains(user.getPhone(), query)
                || contains(user.getBranchCode(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String remarksSuffix(String remarks) {
        return remarks == null || remarks.isBlank() ? "" : ". Remarks: " + remarks.trim();
    }

    private String generateTemporaryPassword() {
        return "Bn"
                + String.format("%04d", random.nextInt(10_000))
                + UPPER.charAt(random.nextInt(UPPER.length()))
                + LOWER.charAt(random.nextInt(LOWER.length()));
    }

    private CbsUserDto toDto(AppUser user) {
        return new CbsUserDto(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.getRole().getLabel(),
                user.isActive(),
                user.getBranchCode(),
                user.getDistrict(),
                user.getEmail(),
                user.getPhone(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
