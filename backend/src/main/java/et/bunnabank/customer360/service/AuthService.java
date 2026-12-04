package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Branch;
import et.bunnabank.customer360.domain.Permission;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.dto.AuthResponse;
import et.bunnabank.customer360.dto.ChangePasswordRequest;
import et.bunnabank.customer360.dto.DemoLoginRequest;
import et.bunnabank.customer360.dto.LoginRequest;
import et.bunnabank.customer360.dto.RegisterRequest;
import et.bunnabank.customer360.dto.UserDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private static final Map<Role, String> DEMO_USERNAMES = new LinkedHashMap<>();

    static {
        DEMO_USERNAMES.put(Role.SUPER_ADMIN, "demo.supervisor");
        DEMO_USERNAMES.put(Role.BRANCH_MANAGER, "demo.manager");
        DEMO_USERNAMES.put(Role.OFFICER, "demo.officer");
        DEMO_USERNAMES.put(Role.TELLER, "demo.teller");
        DEMO_USERNAMES.put(Role.COMPLIANCE, "demo.compliance");
        DEMO_USERNAMES.put(Role.IT_ADMIN, "demo.it");
    }

    private final AppUserRepository userRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final boolean demoEnabled;

    public AuthService(
            AppUserRepository userRepository,
            BranchRepository branchRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            @Value("${app.demo.enabled:false}") boolean demoEnabled
    ) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.demoEnabled = demoEnabled;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account is disabled. Contact an administrator.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        auditService.log(user.getUsername(), "LOGIN", "User", String.valueOf(user.getId()), "Successful login");
        return authResponse(user, "Signed in successfully");
    }

    @Transactional
    public AuthResponse demoLogin(DemoLoginRequest request) {
        if (!demoEnabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo login is disabled on this server");
        }
        Role role = parseDemoRole(request == null ? null : request.role());
        String username = DEMO_USERNAMES.get(role);
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Demo account for " + role.getLabel() + " is not seeded"));

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        auditService.log(user.getUsername(), "DEMO_LOGIN", "User", String.valueOf(user.getId()), "Demo login as " + role.name());
        return authResponse(user, "Demo session started as " + role.getLabel());
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }

        PasswordPolicy.validate(request.password());
        Role role = parsePublicRole(request.role());
        Branch branch = requireRegistrationBranch(request.branchCode());

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setBranchCode(String.valueOf(branch.getSolId()));
        user.setEmail(blankToNull(request.email()));
        user.setPhone(blankToNull(request.phone()));
        user.setDistrict(branch.getDistrict() == null ? "Head Office" : branch.getDistrict());
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);

        auditService.log(username, "REGISTER", "User", String.valueOf(user.getId()), "Self-registered as " + role.name());
        return toDto(user);
    }

    @Transactional(readOnly = true)
    public UserDto me(String username) {
        return toDto(requireUser(username));
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        AppUser user = requireUser(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        PasswordPolicy.validate(request.newPassword());
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be different from the current password");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.log(username, "CHANGE_PASSWORD", "User", String.valueOf(user.getId()), "Password changed");
    }

    public UserDto toDto(AppUser user) {
        return new UserDto(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getRole().name(),
                user.getRole().getLabel(),
                user.isActive(),
                user.getBranchCode(),
                user.getDistrict(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().getPermissions().stream().map(Permission::getCode).sorted().toList()
        );
    }

    private AuthResponse authResponse(AppUser user, String message) {
        return new AuthResponse(message, jwtService.generate(user), toDto(user));
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    /**
     * Public self-registration is limited to Officer and Teller accounts, and
     * both are branch roles. A branch code is therefore mandatory: allowing a
     * branchless branch role would either leak cross-branch data or, with the
     * fail-closed scope rules, leave the new account unable to see anything.
     */
    private Branch requireRegistrationBranch(String rawBranchCode) {
        String branchCode = blankToNull(rawBranchCode);
        if (branchCode == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Branch code is required for Officer and Teller registration");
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

    private Role parsePublicRole(String raw) {
        if (raw == null || raw.isBlank()) return Role.OFFICER;
        String key = raw.trim().toUpperCase();
        return switch (key) {
            case "OFFICER", "CUSTOMER_SERVICE_OFFICER" -> Role.OFFICER;
            case "TELLER" -> Role.TELLER;
            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Public registration is limited to Officer or Teller accounts"
            );
        };
    }

    private Role parseDemoRole(String raw) {
        if (raw == null || raw.isBlank()) return Role.OFFICER;
        String key = raw.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        return switch (key) {
            case "SUPER_ADMIN", "SUPERVISOR", "ADMIN" -> Role.SUPER_ADMIN;
            case "BRANCH_MANAGER", "MANAGER" -> Role.BRANCH_MANAGER;
            case "OFFICER", "CUSTOMER_SERVICE_OFFICER" -> Role.OFFICER;
            case "TELLER" -> Role.TELLER;
            case "COMPLIANCE", "COMPLIANCE_AUDIT", "AUDITOR" -> Role.COMPLIANCE;
            case "IT_ADMIN", "ITADMIN", "IT" -> Role.IT_ADMIN;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown demo role: " + raw);
        };
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
