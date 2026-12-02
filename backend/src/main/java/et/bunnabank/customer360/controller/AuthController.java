package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.AuthResponse;
import et.bunnabank.customer360.dto.ChangePasswordRequest;
import et.bunnabank.customer360.dto.DemoLoginRequest;
import et.bunnabank.customer360.dto.LoginRequest;
import et.bunnabank.customer360.dto.MeResponse;
import et.bunnabank.customer360.dto.MessageResponse;
import et.bunnabank.customer360.dto.RegisterRequest;
import et.bunnabank.customer360.dto.UserDto;
import et.bunnabank.customer360.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/demo-login")
    public AuthResponse demoLogin(@RequestBody(required = false) DemoLoginRequest request) {
        return authService.demoLogin(request);
    }

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        return new MeResponse(authService.me(authentication.getName()));
    }

    @PostMapping("/change-password")
    public MessageResponse changePassword(Authentication authentication,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request);
        return new MessageResponse("Password updated successfully");
    }

    @PostMapping("/logout")
    public MessageResponse logout() {
        return new MessageResponse("Signed out");
    }

    @GetMapping("/demo-roles")
    public List<Map<String, String>> demoRoles() {
        return List.of(
                Map.of("role", "SUPER_ADMIN", "label", "Super Administrator"),
                Map.of("role", "BRANCH_MANAGER", "label", "Branch Manager"),
                Map.of("role", "OFFICER", "label", "Customer Service Officer"),
                Map.of("role", "TELLER", "label", "Teller"),
                Map.of("role", "COMPLIANCE", "label", "Compliance & Audit"),
                Map.of("role", "IT_ADMIN", "label", "IT Administrator")
        );
    }
}
