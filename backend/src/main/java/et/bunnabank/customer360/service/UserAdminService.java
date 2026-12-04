package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Branch;
import et.bunnabank.customer360.domain.Permission;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.CreateUserRequest;
import et.bunnabank.customer360.dto.UpdateUserRoleRequest;
import et.bunnabank.customer360.dto.UpdateUserStatusRequest;
import et.bunnabank.customer360.dto.UserDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class UserAdminService {

    private final AppUserRepository userRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;
    private final AccessService accessService;

    public UserAdminService(
            AppUserRepository userRepository,
            BranchRepository branchRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            AuditService auditService,
            AccessService accessService
    ) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.auditService = auditService;
        this.accessService = accessService;
    }

    @Transactional(readOnly = true)
    public List<UserDto> list(String actor) {
        AppUser actingUser = requireUserByName(actor);
        String branchCode = accessService.scopeBranch(actingUser);
        List<AppUser> users = branchCode == null
                ? userRepository.findAllByOrderByFullNameAsc()
                : userRepository.findByBranchCodeOrderByFullNameAsc(branchCode);
        return users.stream().map(authService::toDto).toList();
    }

    @Transactional
    public UserDto create(CreateUserRequest request, String actor) {
        AppUser actingUser = requireUserByName(actor);
        String branchCode = accessService.scopeBranch(actingUser);

        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }
        PasswordPolicy.validate(request.password());

        Role role = parseRole(request.role());
        assertCanAssignRole(actingUser, role);

        if (branchCode != null) {
            String requestedBranch = trimToNull(request.branchCode());
            if (requestedBranch != null && !requestedBranch.equals(branchCode)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You can only create users in your own branch");
            }
        }

        String effectiveBranch = branchCode != null ? branchCode : trimToNull(request.branchCode());
        Branch branch = isBranchRole(role) ? requireBranchForRole(role, effectiveBranch) : null;

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setBranchCode(branch != null ? String.valueOf(branch.getSolId()) : effectiveBranch);
        user.setDistrict(branch != null && branch.getDistrict() != null
                ? branch.getDistrict()
                : trimToNull(request.district()));
        user.setEmail(trimToNull(request.email()));
        user.setPhone(trimToNull(request.phone()));
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);

        auditService.log(actor, "USER_CREATE", "User", String.valueOf(user.getId()), username + " as " + user.getRole());
        return authService.toDto(user);
    }

    @Transactional
    public UserDto updateRole(Long id, UpdateUserRoleRequest request, String actor) {
        AppUser actingUser = requireUserByName(actor);
        AppUser user = requireUser(id);
        accessService.assertCanManageUser(actingUser, user);
        if (user.getUsername().equals(actor)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot change your own role");
        }
        Role role = parseRole(request.role());
        assertCanAssignRole(actingUser, role);
        if (isBranchRole(role) && trimToNull(user.getBranchCode()) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Assign a branch to this user before giving them a branch role");
        }
        user.setRole(role);
        userRepository.save(user);
        auditService.log(actor, "USER_ROLE_CHANGE", "User", String.valueOf(id), "New role " + role.name());
        return authService.toDto(user);
    }

    @Transactional
    public UserDto updateStatus(Long id, UpdateUserStatusRequest request, String actor) {
        AppUser actingUser = requireUserByName(actor);
        AppUser user = requireUser(id);
        accessService.assertCanManageUser(actingUser, user);
        if (user.getUsername().equals(actor) && !request.active()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot disable your own account");
        }
        user.setActive(request.active());
        userRepository.save(user);
        auditService.log(actor, request.active() ? "USER_ENABLE" : "USER_DISABLE", "User", String.valueOf(id), user.getUsername());
        return authService.toDto(user);
    }

    private AppUser requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private AppUser requireUserByName(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private boolean isBranchRole(Role role) {
        return role == Role.BRANCH_MANAGER || role == Role.OFFICER || role == Role.TELLER;
    }

    private Branch requireBranchForRole(Role role, String rawBranchCode) {
        String branchCode = trimToNull(rawBranchCode);
        if (branchCode == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Branch code is required for " + role.getLabel() + " accounts");
        }
        Integer solId;
        try {
            solId = Integer.valueOf(branchCode);
        } catch (NumberFormatException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Branch code must be a numeric SOL ID, for example 101");
        }
        return branchRepository.findBySolId(solId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown branch code: " + branchCode));
    }

    private void assertCanAssignRole(AppUser actingUser, Role role) {
        boolean restricted = role == Role.OFFICER || role == Role.TELLER;
        if (restricted) return;

        if (!actingUser.getRole().getPermissions().contains(Permission.ROLE_ASSIGN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot assign privileged roles");
        }
    }

    private Role parseRole(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Role is required");
        }
        try {
            return Role.valueOf(raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown role: " + raw);
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
