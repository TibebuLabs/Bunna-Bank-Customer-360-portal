package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Permission;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.CreateUserRequest;
import et.bunnabank.customer360.dto.UpdateUserRoleRequest;
import et.bunnabank.customer360.dto.UpdateUserStatusRequest;
import et.bunnabank.customer360.dto.UserDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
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
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;

    public UserAdminService(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<UserDto> list() {
        return userRepository.findAllByOrderByFullNameAsc().stream().map(authService::toDto).toList();
    }

    @Transactional
    public UserDto create(CreateUserRequest request, String actor) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }
        PasswordPolicy.validate(request.password());

        Role role = parseRole(request.role());
        assertCanAssignRole(actor, role);

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setBranchCode(trimToNull(request.branchCode()));
        user.setDistrict(trimToNull(request.district()));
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
        AppUser user = requireUser(id);
        Role role = parseRole(request.role());
        assertCanAssignRole(actor, role);
        user.setRole(role);
        userRepository.save(user);
        auditService.log(actor, "USER_ROLE_CHANGE", "User", String.valueOf(id), "New role " + role.name());
        return authService.toDto(user);
    }

    @Transactional
    public UserDto updateStatus(Long id, UpdateUserStatusRequest request, String actor) {
        AppUser user = requireUser(id);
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

    private void assertCanAssignRole(String actor, Role role) {
        boolean restricted = role == Role.OFFICER || role == Role.TELLER;
        if (restricted) return;

        AppUser actingUser = userRepository.findByUsername(actor)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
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
